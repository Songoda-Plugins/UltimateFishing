package com.songoda.ultimatefishing.player;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.player.FishingPlayer;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.database.LegacyCaughtDataImporter;
import com.songoda.ultimatefishing.database.LegacyCaughtPlayerDataMigration;
import com.songoda.ultimatefishing.database.LegacyDatabaseGuard;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.database.Database;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public final class PlayerManagerImpl implements PlayerManager {
    private final Map<UUID, FishingPlayer> registeredPlayers = new ConcurrentHashMap<>();
    @Inject
    private UltimateFishing plugin;
    @Inject
    private Database database;
    private YamlConfiguration data;
    private File file;
    private volatile PlayerDataWriter writer;

    public synchronized void load() {
        if (writer != null) return;
        file = new File(plugin.getDataFolder(), "players.yml");
        data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = data.getConfigurationSection("Players");
        if (players != null) {
            for (String id : players.getKeys(false)) {
                try {
                    FishingPlayer player = new FishingPlayer(UUID.fromString(id));
                    ConfigurationSection catches = players.getConfigurationSection(id + ".Caught");
                    if (catches != null) {
                        for (String rarity : catches.getKeys(false)) {
                            player.setCaught(rarity, catches.getInt(rarity));
                        }
                    }
                    registeredPlayers.put(player.getUniqueId(), player);
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("Ignoring invalid player UUID in players.yml: " + id);
                }
            }
        }
        importLegacyCaughtData();
        writer = new PlayerDataWriter(this::snapshot, counters ->
                LegacyCaughtPlayerDataMigration.saveCounters(file.toPath(), data, counters),
                message -> plugin.getLogger().warning("Could not save players.yml: " + message));
        SchedulerUtils.runTaskTimerAsynchronously(plugin, () -> writer.flush(false), 100L, 100L);
    }

    private void importLegacyCaughtData() {
        if (data.getBoolean(LegacyDatabaseGuard.MIGRATION_MARKER, false)) {
            return;
        }

        String databaseName = plugin.getName().toLowerCase(Locale.ROOT);
        boolean hasOldDatabase = LegacyDatabaseGuard.hasOldDatabase(file.toPath().getParent(), databaseName);
        if (database == null || !database.isConnected()) {
            if (hasOldDatabase) {
                throw new IllegalStateException(LegacyDatabaseGuard.oldDatabaseProblem(databaseName));
            }
            return;
        }

        LegacyCaughtDataImporter.LegacyData legacyData;
        try (var connection = database.getConnection()) {
            legacyData = LegacyCaughtDataImporter.read(connection, Database.getTablePrefix() + "caught");
        } catch (Exception exception) {
            if (hasOldDatabase) {
                throw new IllegalStateException(LegacyDatabaseGuard.oldDatabaseProblem(databaseName), exception);
            }
            plugin.getLogger().warning("Legacy caught data was not imported: " + exception.getMessage());
            return;
        }

        warnAboutInvalidLegacyRows(legacyData.invalidRows(), "configured database");
        if (hasOldDatabase && legacyData.records().isEmpty()) {
            throw new IllegalStateException(LegacyDatabaseGuard.oldDatabaseProblem(databaseName));
        }
        try {
            LegacyCaughtPlayerDataMigration.importRecords(file.toPath(), data, registeredPlayers, legacyData.records());
        } catch (IOException | RuntimeException exception) {
            if (hasOldDatabase) {
                throw new IllegalStateException("Could not save migrated catch data. Fix the players.yml write error before restarting UltimateFishing.", exception);
            }
            plugin.getLogger().warning("Could not safely import legacy caught data: " + exception.getMessage());
        }
    }

    private void warnAboutInvalidLegacyRows(int invalidRows, String source) {
        if (invalidRows > 0) {
            plugin.getLogger().warning("Skipped " + invalidRows + " legacy caught row(s) with invalid player UUID or rarity in "
                    + source + "; source data was left untouched for recovery.");
        }
    }

    public synchronized @NotNull FishingPlayer getPlayer(@NotNull Player player) {
        return registeredPlayers.computeIfAbsent(player.getUniqueId(), FishingPlayer::new);
    }

    public @NotNull List<FishingPlayer> getPlayers() {
        return new ArrayList<>(registeredPlayers.values());
    }

    public synchronized void addPlayer(@NotNull FishingPlayer player) {
        registeredPlayers.put(player.getUniqueId(), player);
    }

    public synchronized void recordCatch(@NotNull Player player, @NotNull Rarity rarity) {
        getPlayer(player).addCatch(rarity);
        if (writer != null) {
            writer.markDirty();
        }
    }

    public synchronized void resetPlayer(@NotNull OfflinePlayer player) {
        registeredPlayers.remove(player.getUniqueId());
        if (writer != null) {
            writer.markDirty();
        }
    }

    public void save() {
        PlayerDataWriter current = writer;
        if (current != null) {
            current.flush(true);
        }
    }

    private synchronized Map<UUID, Map<String, Integer>> snapshot() {
        return LegacyCaughtPlayerDataMigration.snapshot(registeredPlayers);
    }
}

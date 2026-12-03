package com.songoda.ultimatefishing.player;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.player.FishingPlayer;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.database.LegacyCaughtDataImporter;
import com.songoda.ultimatefishing.database.LegacyCaughtPlayerDataMigration;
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
import java.nio.file.Path;
import java.sql.SQLException;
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
        if (data.getBoolean("Migration.Legacy Caught Imported", false) || database == null || !database.isConnected()) {
            return;
        }
        Path legacyDatabasePath = plugin.getDataFolder().toPath()
                .resolve(plugin.getName().toLowerCase(Locale.ROOT) + ".db");
        try {
            LegacyCaughtDataImporter.LegacyData legacyData = LegacyCaughtDataImporter.read(
                    legacyDatabasePath, plugin.getName().toLowerCase(Locale.ROOT) + "_caught");
            warnAboutInvalidLegacyRows(legacyData.invalidRows(), "SQLite");
            if (legacyData.tablePresent()) {
                importCaughtRecords(legacyData.records());
                return;
            }
        } catch (SQLException exception) {
            plugin.getLogger().warning("Legacy SQLite caught data was not imported: " + exception.getMessage());
        }

        String table = Database.getTablePrefix() + "caught";
        List<LegacyCaughtDataImporter.CaughtRecord> importedRecords = new ArrayList<>();
        int invalidRows = 0;
        try (var connection = database.getConnection(); var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT uuid, rarity, amount FROM " + table)) {
            while (result.next()) {
                String playerIdValue = result.getString("uuid");
                String rarity = result.getString("rarity");
                if (playerIdValue == null || rarity == null) {
                    invalidRows++;
                    continue;
                }
                try {
                    UUID playerId = UUID.fromString(playerIdValue);
                    int amount = result.getInt("amount");
                    importedRecords.add(new LegacyCaughtDataImporter.CaughtRecord(playerId, rarity, amount));
                } catch (IllegalArgumentException ignored) {
                    invalidRows++;
                }
            }
            warnAboutInvalidLegacyRows(invalidRows, "configured database");
            importCaughtRecords(importedRecords);
        } catch (Exception exception) {
            plugin.getLogger().warning("Legacy caught data was not imported: " + exception.getMessage());
        }
    }

    private void importCaughtRecords(List<LegacyCaughtDataImporter.CaughtRecord> records) {
        try {
            LegacyCaughtPlayerDataMigration.importRecords(file.toPath(), data, registeredPlayers, records);
        } catch (IOException | RuntimeException exception) {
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

package com.songoda.ultimatefishing.player;

import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.database.LegacyCaughtDataImporter;
import com.songoda.ultimatefishing.rarity.Rarity;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.database.Database;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public final class PlayerManagerImpl implements PlayerManager {
    @Inject private UltimateFishing plugin;
    @Inject
    private Database database;
    private final Map<UUID, FishingPlayer> registeredPlayers = new ConcurrentHashMap<>();
    private YamlConfiguration data;
    private File file;

    public synchronized void load() {
        file = new File(plugin.getDataFolder(), "players.yml");
        data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = data.getConfigurationSection("Players");
        if (players != null) {
            for (String id : players.getKeys(false)) {
                try {
                    FishingPlayer player = new FishingPlayer(UUID.fromString(id));
                    ConfigurationSection catches = players.getConfigurationSection(id + ".Caught");
                    if (catches != null) for (String rarity : catches.getKeys(false)) player.setCaught(rarity, catches.getInt(rarity));
                    registeredPlayers.put(player.getUniqueId(), player);
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("Ignoring invalid player UUID in players.yml: " + id);
                }
            }
        }
        importLegacyCaughtData();
    }

    private void importLegacyCaughtData() {
        if (data.getBoolean("Migration.Legacy Caught Imported", false) || database == null || !database.isConnected()) return;
        Path legacyDatabasePath = plugin.getDataFolder().toPath()
                .resolve(plugin.getName().toLowerCase(Locale.ROOT) + ".db");
        try {
            LegacyCaughtDataImporter.LegacyData legacyData = LegacyCaughtDataImporter.read(
                    legacyDatabasePath, plugin.getName().toLowerCase(Locale.ROOT) + "_caught");
            if (legacyData.tablePresent()) {
                if (!legacyData.records().isEmpty()) {
                    backupPlayerData();
                    for (LegacyCaughtDataImporter.CaughtRecord record : legacyData.records()) {
                        adjustCaught(record, record.amount());
                    }
                }
                data.set("Migration.Legacy Caught Imported", true);
                if (!saveData()) {
                    data.set("Migration.Legacy Caught Imported", null);
                    for (LegacyCaughtDataImporter.CaughtRecord record : legacyData.records()) {
                        adjustCaught(record, -record.amount());
                    }
                }
                return;
            }
        } catch (SQLException exception) {
            plugin.getLogger().warning("Legacy SQLite caught data was not imported: " + exception.getMessage());
            return;
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not back up player data before importing legacy catches: " + exception.getMessage());
            return;
        }

        String table = Database.getTablePrefix() + "caught";
        List<LegacyCaughtDataImporter.CaughtRecord> importedRecords = new ArrayList<>();
        try (var connection = database.getConnection(); var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT uuid, rarity, amount FROM " + table)) {
            while (result.next()) {
                try {
                    UUID playerId = UUID.fromString(result.getString("uuid"));
                    String rarity = result.getString("rarity");
                    int amount = result.getInt("amount");
                    LegacyCaughtDataImporter.CaughtRecord record = new LegacyCaughtDataImporter.CaughtRecord(playerId, rarity, amount);
                    importedRecords.add(record);
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("Ignoring invalid UUID in legacy caught data.");
                }
            }
            if (!importedRecords.isEmpty()) {
                backupPlayerData();
            }
            for (LegacyCaughtDataImporter.CaughtRecord record : importedRecords) {
                adjustCaught(record, record.amount());
            }
            data.set("Migration.Legacy Caught Imported", true);
            if (!saveData()) {
                data.set("Migration.Legacy Caught Imported", null);
                for (LegacyCaughtDataImporter.CaughtRecord record : importedRecords) {
                    adjustCaught(record, -record.amount());
                }
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Legacy caught data was not imported: " + exception.getMessage());
        }
    }

    private void backupPlayerData() throws IOException {
        if (file == null || !Files.isRegularFile(file.toPath())) {
            return;
        }
        Path original = file.toPath();
        Path backup = original.resolveSibling(original.getFileName() + ".legacy-caught-backup");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = original.resolveSibling(original.getFileName() + ".legacy-caught-backup-" + suffix++);
        }
        Files.copy(original, backup);
    }

    private void adjustCaught(LegacyCaughtDataImporter.CaughtRecord record, int amount) {
        FishingPlayer player = registeredPlayers.computeIfAbsent(record.playerId(), FishingPlayer::new);
        player.setCaught(record.rarity(), player.getCaught(record.rarity()) + amount);
    }

    public synchronized FishingPlayer getPlayer(Player player) {
        return registeredPlayers.computeIfAbsent(player.getUniqueId(), FishingPlayer::new);
    }

    public List<FishingPlayer> getPlayers() { return new ArrayList<>(registeredPlayers.values()); }
    public synchronized void addPlayer(FishingPlayer player) { registeredPlayers.put(player.getUniqueId(), player); }

    public synchronized void recordCatch(Player player, Rarity rarity) {
        getPlayer(player).addCatch(rarity);
        save();
    }

    public synchronized void resetPlayer(OfflinePlayer player) {
        registeredPlayers.remove(player.getUniqueId());
        save();
    }

    public synchronized void save() {
        saveData();
    }

    private boolean saveData() {
        if (data == null) {
            return false;
        }
        data.set("Players", null);
        for (FishingPlayer player : registeredPlayers.values()) {
            String path = "Players." + player.getUniqueId() + ".Caught";
            for (Map.Entry<String, Integer> entry : player.getCaught().entrySet()) data.set(path + "." + entry.getKey(), entry.getValue());
        }
        Path temporary = null;
        try {
            temporary = Files.createTempFile(file.toPath().getParent(), "players-", ".tmp");
            Files.writeString(temporary, data.saveToString());
            try {
                Files.move(temporary, file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save players.yml: " + exception.getMessage());
            return false;
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    plugin.getLogger().warning("Could not remove temporary player-data file: " + exception.getMessage());
                }
            }
        }
    }
}

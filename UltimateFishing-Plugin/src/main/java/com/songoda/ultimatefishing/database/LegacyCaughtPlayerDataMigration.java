package com.songoda.ultimatefishing.database;

import com.songoda.ultimatefishing.api.player.FishingPlayer;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LegacyCaughtPlayerDataMigration {
    private static final String MIGRATION_MARKER = "Migration.Legacy Caught Imported";

    private LegacyCaughtPlayerDataMigration() {
    }

    public static boolean importRecords(Path playerDataPath, YamlConfiguration data,
                                        Map<UUID, FishingPlayer> players,
                                        List<LegacyCaughtDataImporter.CaughtRecord> records) throws IOException {
        if (data.getBoolean(MIGRATION_MARKER, false)) {
            return false;
        }

        Map<UUID, FishingPlayer> previousPlayers = copyPlayers(players);
        backupPlayerData(playerDataPath);
        try {
            for (LegacyCaughtDataImporter.CaughtRecord record : records) {
                FishingPlayer player = players.computeIfAbsent(record.playerId(), FishingPlayer::new);
                player.setCaught(record.rarity(), player.getCaught(record.rarity()) + record.amount());
            }
            data.set(MIGRATION_MARKER, true);
            savePlayerData(playerDataPath, data, players);
            return true;
        } catch (IOException | RuntimeException exception) {
            data.set(MIGRATION_MARKER, null);
            players.clear();
            players.putAll(previousPlayers);
            throw exception;
        }
    }

    public static void savePlayerData(Path playerDataPath, YamlConfiguration data,
                                      Map<UUID, FishingPlayer> players) throws IOException {
        saveCounters(playerDataPath, data, snapshot(players));
    }

    public static Map<UUID, Map<String, Integer>> snapshot(Map<UUID, FishingPlayer> players) {
        Map<UUID, Map<String, Integer>> counters = new HashMap<>();
        players.forEach((id, player) -> counters.put(id, player.getCaught()));
        return Map.copyOf(counters);
    }

    public static void saveCounters(Path playerDataPath, YamlConfiguration data,
                                    Map<UUID, Map<String, Integer>> counters) throws IOException {
        data.set("Players", null);
        for (var player : counters.entrySet()) {
            String path = "Players." + player.getKey() + ".Caught";
            for (Map.Entry<String, Integer> entry : player.getValue().entrySet()) {
                data.set(path + "." + entry.getKey(), entry.getValue());
            }
        }

        Path temporary = Files.createTempFile(playerDataPath.getParent(), "players-", ".tmp");
        try {
            Files.writeString(temporary, data.saveToString());
            try {
                Files.move(temporary, playerDataPath, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, playerDataPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static Map<UUID, FishingPlayer> copyPlayers(Map<UUID, FishingPlayer> players) {
        Map<UUID, FishingPlayer> copy = new HashMap<>();
        for (FishingPlayer player : players.values()) {
            FishingPlayer playerCopy = new FishingPlayer(player.getUniqueId());
            player.getCaught().forEach(playerCopy::setCaught);
            copy.put(playerCopy.getUniqueId(), playerCopy);
        }
        return copy;
    }

    private static void backupPlayerData(Path playerDataPath) throws IOException {
        if (!Files.isRegularFile(playerDataPath)) {
            return;
        }
        Path backup = playerDataPath.resolveSibling(playerDataPath.getFileName() + ".legacy-caught-backup");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = playerDataPath.resolveSibling(playerDataPath.getFileName() + ".legacy-caught-backup-" + suffix++);
        }
        Files.copy(playerDataPath, backup);
    }
}

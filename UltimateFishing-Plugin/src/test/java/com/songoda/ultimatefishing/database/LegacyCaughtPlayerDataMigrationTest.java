package com.songoda.ultimatefishing.database;

import com.songoda.ultimatefishing.api.player.FishingPlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LegacyCaughtPlayerDataMigrationTest {
    @TempDir
    Path tempDir;

    @Test
    void mergesCaughtRowsBacksUpExistingDataAndDoesNotImportTwice() throws IOException {
        UUID existingPlayerId = UUID.fromString("ba896677-26c3-48a4-b7e2-7a531fc42d73");
        UUID newPlayerId = UUID.fromString("d8730477-3e26-4d2b-9ab8-38b43e5a2c59");
        Path playerDataPath = tempDir.resolve("players.yml");
        String original = "Custom Value: preserve\nPlayers:\n  " + existingPlayerId
                + ":\n    Caught:\n      Huge: 3\n";
        Files.writeString(playerDataPath, original);
        YamlConfiguration data = YamlConfiguration.loadConfiguration(playerDataPath.toFile());
        Map<UUID, FishingPlayer> players = new HashMap<>();
        FishingPlayer existingPlayer = new FishingPlayer(existingPlayerId);
        existingPlayer.setCaught("Huge", 3);
        players.put(existingPlayerId, existingPlayer);
        List<LegacyCaughtDataImporter.CaughtRecord> records = List.of(
                new LegacyCaughtDataImporter.CaughtRecord(existingPlayerId, "Huge", 4),
                new LegacyCaughtDataImporter.CaughtRecord(existingPlayerId, "Tiny", 2),
                new LegacyCaughtDataImporter.CaughtRecord(newPlayerId, "Large", 5));

        assertTrue(LegacyCaughtPlayerDataMigration.importRecords(playerDataPath, data, players, records));

        YamlConfiguration migrated = YamlConfiguration.loadConfiguration(playerDataPath.toFile());
        assertEquals(7, migrated.getInt("Players." + existingPlayerId + ".Caught.Huge"));
        assertEquals(2, migrated.getInt("Players." + existingPlayerId + ".Caught.Tiny"));
        assertEquals(5, migrated.getInt("Players." + newPlayerId + ".Caught.Large"));
        assertEquals("preserve", migrated.getString("Custom Value"));
        assertTrue(migrated.getBoolean("Migration.Legacy Caught Imported"));
        assertEquals(original, Files.readString(playerDataPath.resolveSibling("players.yml.legacy-caught-backup")));
        byte[] firstMigration = Files.readAllBytes(playerDataPath);

        assertFalse(LegacyCaughtPlayerDataMigration.importRecords(playerDataPath, data, players, records));

        assertEquals(7, players.get(existingPlayerId).getCaught("Huge"));
        assertEquals(2, players.get(existingPlayerId).getCaught("Tiny"));
        assertEquals(5, players.get(newPlayerId).getCaught("Large"));
        assertFalse(Files.exists(playerDataPath.resolveSibling("players.yml.legacy-caught-backup-1")));
        assertArrayEquals(firstMigration, Files.readAllBytes(playerDataPath));
    }

    @Test
    void snapshotSurvivesLaterCatchAndResetWithoutLosingUnrelatedYaml() throws IOException {
        UUID id = UUID.randomUUID();
        FishingPlayer player = new FishingPlayer(id);
        player.setCaught("Large", 4);
        Map<UUID, FishingPlayer> players = new HashMap<>();
        players.put(id, player);
        var snapshot = LegacyCaughtPlayerDataMigration.snapshot(players);
        player.setCaught("Large", 5);
        players.clear();
        Path path = tempDir.resolve("players.yml");
        YamlConfiguration data = new YamlConfiguration();
        data.set("Custom", "keep");
        LegacyCaughtPlayerDataMigration.saveCounters(path, data, snapshot);
        assertEquals(4, YamlConfiguration.loadConfiguration(path.toFile()).getInt("Players." + id + ".Caught.Large"));

        LegacyCaughtPlayerDataMigration.saveCounters(path, data, LegacyCaughtPlayerDataMigration.snapshot(players));
        YamlConfiguration reset = YamlConfiguration.loadConfiguration(path.toFile());
        assertNull(reset.get("Players." + id));
        assertEquals("keep", reset.getString("Custom"));
    }

    @Test
    void restoresInMemoryRowsAndLeavesMigrationRetryableWhenSavingFails() {
        UUID playerId = UUID.fromString("fac7405e-6f63-46c5-a2f9-aea546f48446");
        UUID importedPlayerId = UUID.fromString("67ebcb16-8e32-4be0-9978-858696de619f");
        Path playerDataPath = tempDir.resolve("missing").resolve("players.yml");
        YamlConfiguration data = new YamlConfiguration();
        Map<UUID, FishingPlayer> players = new HashMap<>();
        FishingPlayer player = new FishingPlayer(playerId);
        player.setCaught("Huge", 3);
        players.put(playerId, player);
        List<LegacyCaughtDataImporter.CaughtRecord> records = List.of(
                new LegacyCaughtDataImporter.CaughtRecord(playerId, "Huge", 4),
                new LegacyCaughtDataImporter.CaughtRecord(importedPlayerId, "Tiny", 2));

        assertThrows(IOException.class,
                () -> LegacyCaughtPlayerDataMigration.importRecords(playerDataPath, data, players, records));

        assertFalse(data.getBoolean("Migration.Legacy Caught Imported"));
        assertEquals(3, players.get(playerId).getCaught("Huge"));
        assertNull(players.get(importedPlayerId));
        assertFalse(Files.exists(playerDataPath));
    }
}

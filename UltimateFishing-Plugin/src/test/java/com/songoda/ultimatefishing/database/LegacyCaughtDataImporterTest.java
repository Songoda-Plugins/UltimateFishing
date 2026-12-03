package com.songoda.ultimatefishing.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyCaughtDataImporterTest {
    @TempDir
    Path tempDir;

    @Test
    void readsRowsFromTheLegacySqliteTableWithoutMutatingTheSource() throws Exception {
        Path databasePath = tempDir.resolve("ultimatefishing.db");
        UUID playerId = UUID.fromString("ba896677-26c3-48a4-b7e2-7a531fc42d73");
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
             var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE ultimatefishing_caught (uuid VARCHAR(36) NOT NULL, rarity TEXT NOT NULL, amount INT NOT NULL)");
            statement.execute("INSERT INTO ultimatefishing_caught (uuid, rarity, amount) VALUES ('" + playerId + "', 'Huge', 7)");
            statement.execute("INSERT INTO ultimatefishing_caught (uuid, rarity, amount) VALUES ('" + playerId + "', 'Tiny', 4)");
            statement.execute("INSERT INTO ultimatefishing_caught (uuid, rarity, amount) VALUES ('invalid-uuid', 'Legacy Custom', 2)");
        }

        LegacyCaughtDataImporter.LegacyData data = LegacyCaughtDataImporter.read(databasePath, "ultimatefishing_caught");

        assertTrue(data.tablePresent());
        assertEquals(2, data.records().size());
        assertEquals(playerId, data.records().get(0).playerId());
        assertEquals("Huge", data.records().get(0).rarity());
        assertEquals(7, data.records().get(0).amount());
        assertEquals("Tiny", data.records().get(1).rarity());
        assertEquals(4, data.records().get(1).amount());
        assertEquals(1, data.invalidRows());
        assertTrue(Files.isRegularFile(databasePath));
    }

    @Test
    void reportsWhenTheLegacyCaughtTableDoesNotExist() throws Exception {
        Path databasePath = tempDir.resolve("ultimatefishing.db");
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
             var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE unrelated (value TEXT)");
        }

        LegacyCaughtDataImporter.LegacyData data = LegacyCaughtDataImporter.read(databasePath, "ultimatefishing_caught");

        assertFalse(data.tablePresent());
        assertTrue(data.records().isEmpty());
        assertEquals(0, data.invalidRows());
    }
}

package com.songoda.ultimatefishing.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyCaughtDataImporterTest {
    @TempDir
    Path tempDir;

    @Test
    void readsLegacyRowsFromConfiguredH2WithoutChangingTheSource() throws Exception {
        UUID playerId = UUID.fromString("ba896677-26c3-48a4-b7e2-7a531fc42d73");
        try (var connection = DriverManager.getConnection("jdbc:h2:file:" + tempDir.resolve("ultimatefishing"), "sa", "");
             var statement = connection.createStatement()) {
            new LegacyCaughtMigration().migrate(connection, "ultimatefishing_");
            try (var insert = connection.prepareStatement("INSERT INTO ultimatefishing_caught VALUES (?, ?, ?)")) {
                insert.setString(1, playerId.toString());
                insert.setString(2, "Huge");
                insert.setInt(3, 7);
                insert.executeUpdate();
                insert.setString(1, "invalid-uuid");
                insert.executeUpdate();
            }

            var data = LegacyCaughtDataImporter.read(connection, "ultimatefishing_caught");
            assertEquals(1, data.records().size());
            assertEquals(new LegacyCaughtDataImporter.CaughtRecord(playerId, "Huge", 7), data.records().get(0));
            assertEquals(1, data.invalidRows());
            try (var rows = statement.executeQuery("SELECT COUNT(*) FROM ultimatefishing_caught")) {
                assertTrue(rows.next());
                assertEquals(2, rows.getInt(1));
            }
        }
    }

    @Test
    void readsFromAH2ConnectionInMySqlCompatibilityMode() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:legacy_mysql;MODE=MySQL", "sa", "")) {
            new LegacyCaughtMigration().migrate(connection, "ultimatefishing_");
            var data = LegacyCaughtDataImporter.read(connection, "ultimatefishing_caught");
            assertTrue(data.records().isEmpty());
            assertEquals(0, data.invalidRows());
        }
    }
}

package com.songoda.ultimatefishing.database;

import org.sqlite.SQLiteConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class LegacyCaughtDataImporter {
    private LegacyCaughtDataImporter() {
    }

    public static LegacyData read(Path databasePath, String tableName) throws SQLException {
        if (!Files.isRegularFile(databasePath)) {
            return new LegacyData(false, List.of(), 0);
        }
        if (!tableName.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("Invalid legacy table name: " + tableName);
        }

        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);
        String connectionUrl = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        try (var connection = DriverManager.getConnection(connectionUrl, config.toProperties());
             var tableStatement = connection.prepareStatement(
                     "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            tableStatement.setString(1, tableName);
            try (var tableResult = tableStatement.executeQuery()) {
                if (!tableResult.next()) {
                    return new LegacyData(false, List.of(), 0);
                }
            }

            List<CaughtRecord> records = new ArrayList<>();
            int invalidRows = 0;
            try (var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT uuid, rarity, amount FROM " + tableName)) {
                while (result.next()) {
                    String playerId = result.getString("uuid");
                    String rarity = result.getString("rarity");
                    if (playerId == null || rarity == null) {
                        invalidRows++;
                        continue;
                    }
                    try {
                        records.add(new CaughtRecord(
                                UUID.fromString(playerId),
                                rarity,
                                result.getInt("amount")));
                    } catch (IllegalArgumentException exception) {
                        invalidRows++;
                    }
                }
            }
            return new LegacyData(true, List.copyOf(records), invalidRows);
        }
    }

    public record LegacyData(boolean tablePresent, List<CaughtRecord> records, int invalidRows) {
    }

    public record CaughtRecord(UUID playerId, String rarity, int amount) {
    }
}

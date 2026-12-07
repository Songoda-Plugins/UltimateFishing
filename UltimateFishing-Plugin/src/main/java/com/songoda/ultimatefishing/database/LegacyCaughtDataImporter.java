package com.songoda.ultimatefishing.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class LegacyCaughtDataImporter {
    private LegacyCaughtDataImporter() {
    }

    public static LegacyData read(Connection connection, String tableName) throws SQLException {
        if (!tableName.matches("[a-zA-Z0-9_]+")) {
            throw new IllegalArgumentException("Invalid legacy table name: " + tableName);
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
                    records.add(new CaughtRecord(UUID.fromString(playerId), rarity, result.getInt("amount")));
                } catch (IllegalArgumentException exception) {
                    invalidRows++;
                }
            }
        }
        return new LegacyData(List.copyOf(records), invalidRows);
    }

    public record LegacyData(List<CaughtRecord> records, int invalidRows) {
    }

    public record CaughtRecord(UUID playerId, String rarity, int amount) {
    }
}

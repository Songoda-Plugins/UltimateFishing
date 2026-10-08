package com.songoda.ultimatefishing.database;

import com.songoda.core.vortexcore.database.DataMigration;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Keeps the legacy caught-fish table available for the one-time player-data import. */
public final class LegacyCaughtMigration extends DataMigration {
    public LegacyCaughtMigration() {
        super(1);
    }

    @Override
    public void migrate(Connection connection, String tablePrefix) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix
                    + "caught (uuid VARCHAR(36) NOT NULL, rarity VARCHAR(128) NOT NULL, amount INT NOT NULL)");
        }
    }
}

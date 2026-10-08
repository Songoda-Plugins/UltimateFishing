package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyDatabaseConfigMigrationTest {
    @TempDir
    Path tempDir;

    @Test
    void movesLegacySqliteConfigurationToSupportedH2AndPreservesConnectionValues() throws IOException {
        Path configPath = copyLegacyFixture();

        boolean migrated = LegacyDatabaseConfigMigration.migrate(configPath);

        YamlConfiguration config = YamlConfiguration.loadConfiguration(configPath.toFile());
        assertTrue(migrated);
        assertEquals("H2", config.getString("Connection Settings.Type"));
        assertEquals("legacy-database-host", config.getString("Connection Settings.Hostname"));
        assertEquals(3312, config.getInt("Connection Settings.Port"));
        assertEquals("legacy-user", config.getString("Connection Settings.Username"));
        assertEquals("legacy-password", config.getString("Connection Settings.Password"));
        assertEquals("legacy-database", config.getString("Connection Settings.Database"));
        assertEquals(8, config.getInt("Connection Settings.Pool Size"));
        assertEquals(true, config.getBoolean("Connection Settings.Use SSL"));
        assertTrue(Files.exists(configPath.resolveSibling("database.yml.legacy-sqlite-backup")));
    }

    @Test
    void doesNotRewriteSupportedOrAlreadyMigratedDatabaseSettings() throws IOException {
        Path configPath = tempDir.resolve("database.yml");
        String source = "Connection Settings:\n  Type: MYSQL\n  Hostname: db.example\n";
        Files.writeString(configPath, source);

        boolean migrated = LegacyDatabaseConfigMigration.migrate(configPath);

        assertFalse(migrated);
        assertEquals(source, Files.readString(configPath));
        assertFalse(Files.exists(configPath.resolveSibling("database.yml.legacy-sqlite-backup")));
    }

    private Path copyLegacyFixture() throws IOException {
        Path configPath = tempDir.resolve("database.yml");
        try (InputStream fixture = getClass().getResourceAsStream("/legacy-database.yml")) {
            if (fixture == null) {
                throw new IOException("Legacy database config fixture is missing");
            }
            Files.copy(fixture, configPath);
        }
        return configPath;
    }
}

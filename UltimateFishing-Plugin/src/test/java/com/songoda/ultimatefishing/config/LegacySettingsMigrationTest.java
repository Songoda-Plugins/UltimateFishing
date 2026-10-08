package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacySettingsMigrationTest {
    @TempDir
    Path tempDir;

    @Test
    void migratesLegacyEconomyAndGlassSettingsWithoutDroppingOtherValues() throws IOException {
        Path configPath = copyLegacyFixture();

        boolean migrated = LegacySettingsMigration.migrate(configPath, Set.of("Reserve")::contains);

        YamlConfiguration migratedConfig = YamlConfiguration.loadConfiguration(configPath.toFile());
        assertTrue(migrated);
        assertEquals("Reserve", migratedConfig.getString("Main.Economy"));
        assertEquals("GRAY_STAINED_GLASS_PANE", migratedConfig.getString("Interfaces.Glass Type 1"));
        assertEquals("BLUE_STAINED_GLASS_PANE", migratedConfig.getString("Interfaces.Glass Type 2"));
        assertEquals("BLACK_STAINED_GLASS_PANE", migratedConfig.getString("Interfaces.Glass Type 3"));
        assertEquals(12.5, migratedConfig.getDouble("Main.Default Critical Cast Chance"));
        assertEquals("keep-this", migratedConfig.getString("Custom.Operator Value"));
        assertTrue(migratedConfig.getBoolean("Migration.Legacy Settings Imported"));
        assertTrue(Files.exists(configPath.resolveSibling("config.yml.legacy-backup")));
    }

    @Test
    void migrationIsIdempotent() throws IOException {
        Path configPath = copyLegacyFixture();
        LegacySettingsMigration.migrate(configPath, Set.of("Reserve")::contains);

        boolean migratedAgain = LegacySettingsMigration.migrate(configPath, Set.of("Vault", "Reserve")::contains);

        assertFalse(migratedAgain);
        assertFalse(Files.exists(configPath.resolveSibling("config.yml.legacy-backup-1")));
    }

    @Test
    void migrationDoesNotOverwriteAnExistingBackup() throws IOException {
        Path configPath = copyLegacyFixture();
        Path existingBackup = configPath.resolveSibling("config.yml.legacy-backup");
        Files.writeString(existingBackup, "prior-backup");

        LegacySettingsMigration.migrate(configPath, Set.of("Reserve")::contains);

        assertEquals("prior-backup", Files.readString(existingBackup));
        assertTrue(Files.exists(configPath.resolveSibling("config.yml.legacy-backup-1")));
    }

    @Test
    void modernConfigIsLeftUntouched() throws IOException {
        Path configPath = tempDir.resolve("config.yml");
        String source = "Main:\n  Economy: PlayerPoints\nInterfaces:\n  Glass Type 1: BLUE_STAINED_GLASS_PANE\n";
        Files.writeString(configPath, source);

        boolean migrated = LegacySettingsMigration.migrate(configPath, provider -> true);

        assertFalse(migrated);
        assertEquals(source, Files.readString(configPath));
        assertFalse(Files.exists(configPath.resolveSibling("config.yml.legacy-backup")));
    }

    private Path copyLegacyFixture() throws IOException {
        Path configPath = tempDir.resolve("config.yml");
        try (InputStream fixture = getClass().getResourceAsStream("/legacy-config.yml")) {
            if (fixture == null) {
                throw new IOException("Legacy config fixture is missing");
            }
            Files.copy(fixture, configPath);
        }
        return configPath;
    }
}

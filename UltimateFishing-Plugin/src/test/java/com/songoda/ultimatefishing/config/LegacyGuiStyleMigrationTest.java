package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyGuiStyleMigrationTest {
    @TempDir
    Path directory;

    @Test
    void importsNormalizedLegacyMaterialsIntoDefaultMenus() throws Exception {
        prepareLegacyConfig();
        Path gui = prepareGui("leaderboard.yml");
        try (InputStream defaults = getClass().getResourceAsStream("/gui/leaderboard.yml")) {
            assertTrue(LegacyGuiStyleMigration.migrate(directory.resolve("config.yml"), gui.getParent(), Map.of("leaderboard.yml", defaults)));
        }
        YamlConfiguration migrated = YamlConfiguration.loadConfiguration(gui.toFile());
        assertEquals("RED_STAINED_GLASS_PANE", migrated.getString("Filler"));
        assertEquals("GREEN_STAINED_GLASS_PANE", migrated.getString("Corner Filler"));
        assertEquals("GOLD_NUGGET", migrated.getString("Items.Previous Page.Material"));
        assertEquals("DIAMOND", migrated.getString("Items.Next Page.Material"));
        assertTrue(Files.isRegularFile(gui.resolveSibling("leaderboard.yml.legacy-style-backup")));
    }

    @Test
    void preservesModernCustomizationAndDoesNotImportTwice() throws Exception {
        prepareLegacyConfig();
        Path gui = prepareGui("sell.yml");
        YamlConfiguration customized = YamlConfiguration.loadConfiguration(gui.toFile());
        customized.set("Filler", "YELLOW_STAINED_GLASS_PANE");
        customized.save(gui.toFile());
        try (InputStream defaults = getClass().getResourceAsStream("/gui/sell.yml")) {
            assertTrue(LegacyGuiStyleMigration.migrate(directory.resolve("config.yml"), gui.getParent(), Map.of("sell.yml", defaults)));
        }
        assertEquals("YELLOW_STAINED_GLASS_PANE", YamlConfiguration.loadConfiguration(gui.toFile()).getString("Filler"));
        try (InputStream defaults = getClass().getResourceAsStream("/gui/sell.yml")) {
            assertFalse(LegacyGuiStyleMigration.migrate(directory.resolve("config.yml"), gui.getParent(), Map.of("sell.yml", defaults)));
        }
    }

    @Test
    void importsStyleAfterLegacySettingsWithoutLocaleFile() throws Exception {
        prepareLegacyConfig();
        Files.deleteIfExists(directory.resolve("en_US.lang"));
        Path gui = prepareGui("leaderboard.yml");
        try (InputStream defaults = getClass().getResourceAsStream("/gui/leaderboard.yml")) {
            assertTrue(LegacyGuiStyleMigration.migrate(directory.resolve("config.yml"), gui.getParent(), Map.of("leaderboard.yml", defaults)));
        }
        assertEquals("RED_STAINED_GLASS_PANE", YamlConfiguration.loadConfiguration(gui.toFile()).getString("Filler"));
    }

    private void prepareLegacyConfig() throws Exception {
        Path config = directory.resolve("config.yml");
        Files.writeString(config, "Interfaces:\n  Glass Type 2: 13\n  Glass Type 3: 14\n  Back Item: GOLD_NUGGET\n  Next Item: DIAMOND\nSystem:\n  Language Mode: en_US\n");
        try (InputStream legacyLocale = getClass().getResourceAsStream("/migration/en_US.lang")) {
            Files.copy(legacyLocale, directory.resolve("en_US.lang"));
        }
        assertTrue(LegacySettingsMigration.migrate(config, provider -> false));
    }

    private Path prepareGui(String name) throws Exception {
        Path guiDirectory = Files.createDirectories(directory.resolve("gui"));
        Path target = guiDirectory.resolve(name);
        try (InputStream defaults = getClass().getResourceAsStream("/gui/" + name)) {
            Files.copy(defaults, target);
        }
        return target;
    }
}

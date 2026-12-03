package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Objects;

/**
 * Imports the legacy interface materials while preserving customized modern GUI values.
 */
public final class LegacyGuiStyleMigration {
    private LegacyGuiStyleMigration() {
    }

    public static boolean migrate(Path legacyConfigPath, Path guiDirectory, Map<String, InputStream> defaults) throws IOException {
        YamlConfiguration legacy = YamlConfiguration.loadConfiguration(legacyConfigPath.toFile());
        if (!hasLegacyStyleSource(legacy, legacyConfigPath)) {
            return false;
        }
        boolean changed = false;
        for (Map.Entry<String, InputStream> entry : defaults.entrySet()) {
            Path target = guiDirectory.resolve(entry.getKey());
            if (entry.getValue() == null || !Files.isRegularFile(target)) {
                continue;
            }
            YamlConfiguration gui = YamlConfiguration.loadConfiguration(target.toFile());
            if (gui.getBoolean("Migration.Legacy Style Imported")) {
                continue;
            }
            YamlConfiguration bundled = YamlConfiguration.loadConfiguration(new InputStreamReader(entry.getValue(), StandardCharsets.UTF_8));
            copyMaterial(gui, bundled, "Filler", legacy.getString("Interfaces.Glass Type 3"));
            copyMaterial(gui, bundled, "Corner Filler", legacy.getString("Interfaces.Glass Type 2"));
            if (entry.getKey().equals("bait-shop.yml")) {
                copyMaterial(gui, bundled, "Items.Back.Material", legacy.getString("Interfaces.Back Item"));
            }
            if (entry.getKey().equals("leaderboard.yml")) {
                copyMaterial(gui, bundled, "Items.Previous Page.Material", legacy.getString("Interfaces.Back Item"));
                copyMaterial(gui, bundled, "Items.Next Page.Material", legacy.getString("Interfaces.Next Item"));
            }
            gui.set("Migration.Legacy Style Imported", true);
            Path backup = target.resolveSibling(target.getFileName() + ".legacy-style-backup");
            int suffix = 1;
            while (Files.exists(backup)) {
                backup = target.resolveSibling(target.getFileName() + ".legacy-style-backup-" + suffix++);
            }
            Files.copy(target, backup);
            Path temporary = Files.createTempFile(guiDirectory, "legacy-style-", ".tmp");
            try {
                Files.writeString(temporary, gui.saveToString());
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
            changed = true;
        }
        return changed;
    }

    private static boolean hasLegacyStyleSource(YamlConfiguration legacy, Path legacyConfigPath) {
        if (legacy.getBoolean("Migration.Legacy Settings Imported")) {
            return true;
        }
        String language = legacy.getString("System.Language Mode", "en_US");
        return language.matches("[A-Za-z0-9_-]+")
                && Files.isRegularFile(legacyConfigPath.resolveSibling(language + ".lang"));
    }

    private static void copyMaterial(YamlConfiguration gui, YamlConfiguration bundled, String key, String value) {
        if (value != null && (!gui.contains(key) || Objects.equals(gui.get(key), bundled.get(key)))) {
            gui.set(key, value);
        }
    }
}

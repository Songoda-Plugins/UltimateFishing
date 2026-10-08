package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.function.Predicate;

public final class LegacySettingsMigration {
    private static final Map<Integer, String> LEGACY_GLASS_COLORS = Map.ofEntries(
            Map.entry(0, "WHITE_STAINED_GLASS_PANE"),
            Map.entry(1, "ORANGE_STAINED_GLASS_PANE"),
            Map.entry(2, "MAGENTA_STAINED_GLASS_PANE"),
            Map.entry(3, "LIGHT_BLUE_STAINED_GLASS_PANE"),
            Map.entry(4, "YELLOW_STAINED_GLASS_PANE"),
            Map.entry(5, "LIME_STAINED_GLASS_PANE"),
            Map.entry(6, "PINK_STAINED_GLASS_PANE"),
            Map.entry(7, "GRAY_STAINED_GLASS_PANE"),
            Map.entry(8, "LIGHT_GRAY_STAINED_GLASS_PANE"),
            Map.entry(9, "CYAN_STAINED_GLASS_PANE"),
            Map.entry(10, "PURPLE_STAINED_GLASS_PANE"),
            Map.entry(11, "BLUE_STAINED_GLASS_PANE"),
            Map.entry(12, "BROWN_STAINED_GLASS_PANE"),
            Map.entry(13, "GREEN_STAINED_GLASS_PANE"),
            Map.entry(14, "RED_STAINED_GLASS_PANE"),
            Map.entry(15, "BLACK_STAINED_GLASS_PANE"));

    private LegacySettingsMigration() {
    }

    public static boolean migrate(Path configPath, Predicate<String> economyProviderAvailable) throws IOException {
        if (!Files.isRegularFile(configPath)) {
            return false;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(configPath.toFile());
        if (config.getBoolean("Migration.Legacy Settings Imported")) {
            return false;
        }
        String economyKey = firstAvailableEconomy(config, economyProviderAvailable);
        boolean changed = economyKey != null;
        if (economyKey != null) {
            config.set("Main.Economy", economyKey);
        }
        changed |= migrateGlass(config, "Interfaces.Glass Type 1");
        changed |= migrateGlass(config, "Interfaces.Glass Type 2");
        changed |= migrateGlass(config, "Interfaces.Glass Type 3");
        if (!changed) {
            return false;
        }
        config.set("Migration.Legacy Settings Imported", true);

        createBackup(configPath);
        Path temporaryPath = Files.createTempFile(configPath.getParent(), "ultimatefishing-config-", ".yml.tmp");
        try {
            Files.writeString(temporaryPath, config.saveToString());
            replaceConfig(temporaryPath, configPath);
        } finally {
            Files.deleteIfExists(temporaryPath);
        }
        return true;
    }

    private static String firstAvailableEconomy(YamlConfiguration config, Predicate<String> economyProviderAvailable) {
        if (config.getBoolean("Economy.Use Vault Economy") && economyProviderAvailable.test("Vault")) {
            return "Vault";
        }
        if (config.getBoolean("Economy.Use Reserve Economy") && economyProviderAvailable.test("Reserve")) {
            return "Reserve";
        }
        if (config.getBoolean("Economy.Use Player Points Economy") && economyProviderAvailable.test("PlayerPoints")) {
            return "PlayerPoints";
        }
        return null;
    }

    private static boolean migrateGlass(YamlConfiguration config, String path) {
        Object value = config.get(path);
        if (value instanceof Number number) {
            String material = LEGACY_GLASS_COLORS.get(number.intValue());
            if (material != null) {
                config.set(path, material);
                return true;
            }
        }
        return false;
    }

    private static Path createBackup(Path configPath) throws IOException {
        Path backup = configPath.resolveSibling(configPath.getFileName() + ".legacy-backup");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = configPath.resolveSibling(configPath.getFileName() + ".legacy-backup-" + suffix++);
        }
        return Files.copy(configPath, backup);
    }

    private static void replaceConfig(Path temporaryPath, Path configPath) throws IOException {
        try {
            Files.move(temporaryPath, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporaryPath, configPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

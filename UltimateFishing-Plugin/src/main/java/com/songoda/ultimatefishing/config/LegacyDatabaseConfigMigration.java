package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class LegacyDatabaseConfigMigration {
    private LegacyDatabaseConfigMigration() {
    }

    public static boolean migrate(Path databaseConfigPath) throws IOException {
        if (!Files.isRegularFile(databaseConfigPath)) {
            return false;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(databaseConfigPath.toFile());
        String type = config.getString("Connection Settings.Type", "");
        if (!"SQLITE".equalsIgnoreCase(type)) {
            return false;
        }

        config.set("Connection Settings.Type", "H2");
        createBackup(databaseConfigPath);
        Path temporaryPath = Files.createTempFile(databaseConfigPath.getParent(), "ultimatefishing-database-", ".yml.tmp");
        try {
            Files.writeString(temporaryPath, config.saveToString());
            replaceConfig(temporaryPath, databaseConfigPath);
        } finally {
            Files.deleteIfExists(temporaryPath);
        }
        return true;
    }

    private static void createBackup(Path configPath) throws IOException {
        Path backup = configPath.resolveSibling(configPath.getFileName() + ".legacy-sqlite-backup");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = configPath.resolveSibling(configPath.getFileName() + ".legacy-sqlite-backup-" + suffix++);
        }
        Files.copy(configPath, backup);
    }

    private static void replaceConfig(Path temporaryPath, Path configPath) throws IOException {
        try {
            Files.move(temporaryPath, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporaryPath, configPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

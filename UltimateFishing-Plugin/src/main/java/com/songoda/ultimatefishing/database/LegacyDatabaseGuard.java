package com.songoda.ultimatefishing.database;

import org.bukkit.configuration.file.YamlConfiguration;

import java.nio.file.Files;
import java.nio.file.Path;

public final class LegacyDatabaseGuard {
    public static final String MIGRATION_MARKER = "Migration.Legacy Caught Imported";
    private static final String UPGRADE_INSTRUCTIONS = "Back up the plugin data and run a compatible UltimateFishing 3.x build with its SQLite-to-H2 converter on a copy. Verify that H2 contains the old catches before installing v4.";

    private LegacyDatabaseGuard() {
    }

    public static String startupProblem(Path dataDirectory, String databaseName) {
        Path configPath = dataDirectory.resolve("database.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configPath.toFile());
        String type = config.getString("Connection Settings.Type", "H2").trim();
        if ("SQLITE".equalsIgnoreCase(type)) {
            return "UltimateFishing v4 cannot open SQLite. " + UPGRADE_INSTRUCTIONS;
        }
        if ("H2".equalsIgnoreCase(type) && hasOldDatabase(dataDirectory, databaseName)
                && !Files.isRegularFile(dataDirectory.resolve(databaseName + ".mv.db"))) {
            YamlConfiguration players = YamlConfiguration.loadConfiguration(dataDirectory.resolve("players.yml").toFile());
            if (!players.getBoolean(MIGRATION_MARKER, false)) {
                return oldDatabaseProblem(databaseName);
            }
        }
        return null;
    }

    public static boolean hasOldDatabase(Path dataDirectory, String databaseName) {
        return Files.isRegularFile(dataDirectory.resolve(databaseName + ".db"));
    }

    public static String oldDatabaseProblem(String databaseName) {
        return "Found " + databaseName + ".db, but no migrated catch records. UltimateFishing v4 will not start with empty catch data. " + UPGRADE_INSTRUCTIONS;
    }
}

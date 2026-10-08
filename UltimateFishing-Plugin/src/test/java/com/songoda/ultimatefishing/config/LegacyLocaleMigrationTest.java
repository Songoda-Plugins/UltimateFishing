package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyLocaleMigrationTest {
    @TempDir
    Path tempDirectory;

    @Test
    void migratesLegacyOverridesAndKeepsCurrentOverrides() throws IOException {
        Path legacyLocale = tempDirectory.resolve("en_US.lang");
        Path currentLocale = tempDirectory.resolve("lang.yml");
        YamlConfiguration legacy = loadResource("/legacy/en_US.lang");
        legacy.set("general.nametag.prefix", "&8[&bFishing&8] ");
        legacy.set("interface.general.ecoFormat", "&aCoins: %cost%");
        legacy.set("interface.bait.cannotafford", "&cYou need more coins.");
        legacy.set("event.catch.broadcast", "&6%username% caught &6%rarity%!");
        legacy.set("command.resetplayer.success", "&aProgress cleared.");
        legacy.set("command.give.invalidplayer", "&eMissing player: %player%");
        legacy.set("command.give.invalidbait", "&cBad bait: %bait%");
        legacy.set("command.give.invalidamount", "&cBad number: %amount%");
        legacy.set("interface.sell.title", "&6My Sell");
        legacy.set("interface.sell.sellfor", "&aSell for %price%!");
        legacy.set("interface.leaderboard.item", "&7Caught %type% fish: &6%amount%");
        legacy.set("interface.bait.title", "&bMy Bait Shop");
        legacy.save(legacyLocale.toFile());

        YamlConfiguration current = loadResource("/lang.yml");
        current.set("Commands.Reset", "<yellow>Current language override");
        current.save(currentLocale.toFile());
        byte[] currentBeforeMigration = Files.readAllBytes(currentLocale);

        assertTrue(migrate(legacyLocale, currentLocale));

        YamlConfiguration migrated = YamlConfiguration.loadConfiguration(currentLocale.toFile());
        assertEquals("<dark_gray>[</dark_gray><aqua>Fishing</aqua><dark_gray>] ", migrated.getString("General.Plugin Prefix"));
        assertEquals("<green>Coins: <cost>", migrated.getString("General.Economy Format"));
        assertEquals("<red>You need more coins.", migrated.getString("GUI.Cannot Afford"));
        assertEquals("<gold><username> caught </gold><gold><rarity>!", migrated.getString("Events.Catch Broadcast"));
        assertEquals("<yellow>Current language override", migrated.getString("Commands.Reset"));
        assertEquals("<yellow>Missing player: <player>", migrated.getString("Commands.Invalid Player"));
        assertEquals("<red>Bad bait: <bait>", migrated.getString("Commands.Invalid Bait"));
        assertEquals("<red>Bad number: <amount>", migrated.getString("Commands.Invalid Amount"));
        assertTrue(migrated.getBoolean("Migration.Legacy Locale Imported"));
        assertTrue(Files.exists(tempDirectory.resolve("lang.yml.legacy-locale-backup")));
        assertFalse(migrate(legacyLocale, currentLocale));
        assertTrue(Files.exists(legacyLocale));
        assertArrayEquals(currentBeforeMigration, Files.readAllBytes(tempDirectory.resolve("lang.yml.legacy-locale-backup")));

        Path guiDirectory = Files.createDirectory(tempDirectory.resolve("gui"));
        Path sellGui = copyResource("/gui/sell.yml", guiDirectory.resolve("sell.yml"));
        Path baitGui = copyResource("/gui/bait-shop.yml", guiDirectory.resolve("bait-shop.yml"));
        Path leaderboardGui = copyResource("/gui/leaderboard.yml", guiDirectory.resolve("leaderboard.yml"));
        YamlConfiguration baitConfig = YamlConfiguration.loadConfiguration(baitGui.toFile());
        baitConfig.set("Title", "<yellow>Current bait shop title");
        baitConfig.save(baitGui.toFile());

        assertTrue(migrateGui(legacyLocale, guiDirectory));
        YamlConfiguration migratedSell = YamlConfiguration.loadConfiguration(sellGui.toFile());
        YamlConfiguration migratedBait = YamlConfiguration.loadConfiguration(baitGui.toFile());
        YamlConfiguration migratedLeaderboard = YamlConfiguration.loadConfiguration(leaderboardGui.toFile());
        assertEquals("<gold>My Sell", migratedSell.getString("Title"));
        assertEquals("<green>Sell for <price>!", migratedSell.getStringList("Items.Sell All.Lore").get(0));
        assertEquals("<yellow>Current bait shop title", migratedBait.getString("Title"));
        assertEquals("<gray>Caught <rarity> fish: </gray><gold><amount>", migratedLeaderboard.getString("Items.Rarity Catch Entry.Name"));
        assertTrue(Files.exists(guiDirectory.resolve("sell.yml.legacy-locale-backup")));
    }

    @Test
    void skipsBundledLegacyDefaults() throws IOException {
        Path legacyLocale = tempDirectory.resolve("en_US.lang");
        Path currentLocale = tempDirectory.resolve("lang.yml");
        Files.copy(resourcePath(), legacyLocale);
        YamlConfiguration current = loadResource("/lang.yml");
        current.save(currentLocale.toFile());

        assertFalse(migrate(legacyLocale, currentLocale));
        assertFalse(Files.exists(tempDirectory.resolve("lang.yml.legacy-locale-backup")));
    }

    private boolean migrate(Path legacyLocale, Path currentLocale) throws IOException {
        try (InputStream bundledLegacy = getClass().getResourceAsStream("/migration/en_US.lang");
             InputStream bundledCurrent = getClass().getResourceAsStream("/lang.yml")) {
            return LegacyLocaleMigration.migrate(legacyLocale, currentLocale, bundledLegacy, bundledCurrent);
        }
    }

    private boolean migrateGui(Path legacyLocale, Path guiDirectory) throws IOException {
        try (InputStream bundledLegacy = getClass().getResourceAsStream("/migration/en_US.lang");
             InputStream bundledSell = getClass().getResourceAsStream("/gui/sell.yml");
             InputStream bundledBaitShop = getClass().getResourceAsStream("/gui/bait-shop.yml");
             InputStream bundledLeaderboard = getClass().getResourceAsStream("/gui/leaderboard.yml")) {
            return LegacyGuiLocaleMigration.migrate(legacyLocale, guiDirectory, bundledLegacy,
                    Map.of("sell.yml", bundledSell, "bait-shop.yml", bundledBaitShop, "leaderboard.yml", bundledLeaderboard));
        }
    }

    private YamlConfiguration loadResource(String resource) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream(resource)) {
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    private Path resourcePath() throws IOException {
        Path path = tempDirectory.resolve("legacy-fixture.lang");
        try (InputStream stream = getClass().getResourceAsStream("/legacy/en_US.lang")) {
            Files.copy(stream, path);
        }
        return path;
    }

    private Path copyResource(String resource, Path destination) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream(resource)) {
            Files.copy(stream, destination);
        }
        return destination;
    }
}

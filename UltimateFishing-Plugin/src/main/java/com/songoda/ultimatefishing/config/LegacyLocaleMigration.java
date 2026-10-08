package com.songoda.ultimatefishing.config;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

public final class LegacyLocaleMigration {
    private static final String MIGRATION_MARKER = "Migration.Legacy Locale Imported";
    private static final List<LocaleEntry> ENTRIES = List.of(
            new LocaleEntry("general.nametag.prefix", "General.Plugin Prefix", Map.of()),
            new LocaleEntry("interface.general.ecoFormat", "General.Economy Format", Map.of("cost", "cost")),
            new LocaleEntry("interface.bait.cannotafford", "GUI.Cannot Afford", Map.of()),
            new LocaleEntry("object.bait.name", "Items.Bait Name", Map.of("bait", "bait")),
            new LocaleEntry("object.bait.lore", "Items.Bait Lore", Map.of()),
            new LocaleEntry("object.bait.baited", "Items.Baited Rod Lore", Map.of("bait", "bait", "uses", "remaining", "max", "max")),
            new LocaleEntry("event.general.critical", "Events.Critical", Map.of()),
            new LocaleEntry("event.sell.success", "Events.Sell Success", Map.of("total", "total")),
            new LocaleEntry("event.sell.fail", "Events.Sell Failed", Map.of()),
            new LocaleEntry("event.catch.broadcast", "Events.Catch Broadcast", Map.of("username", "username", "rarity", "rarity")),
            new LocaleEntry("command.sellall.success", "Commands.Sell All Success", Map.of("total", "total")),
            new LocaleEntry("command.sellall.fail", "Commands.Sell All Failed", Map.of()),
            new LocaleEntry("command.give.sender", "Commands.Bait Given Sender", Map.of("player", "player", "amount", "amount", "bait", "bait")),
            new LocaleEntry("command.give.receiver", "Commands.Bait Given", Map.of("amount", "amount", "bait", "bait")),
            new LocaleEntry("command.give.invalidplayer", "Commands.Invalid Player", Map.of("player", "player")),
            new LocaleEntry("command.give.invalidbait", "Commands.Invalid Bait", Map.of("bait", "bait")),
            new LocaleEntry("command.give.invalidamount", "Commands.Invalid Amount", Map.of("amount", "amount")),
            new LocaleEntry("command.resetplayer.success", "Commands.Reset", Map.of()),
            new LocaleEntry("tournament.autoentry", "Tournament.Auto Entry", Map.of()),
            new LocaleEntry("tournament.catch", "Tournament.Catch", Map.of("rarity", "rarity", "points", "points", "total", "total")),
            new LocaleEntry("tournament.commands.start", "Tournament.Help Start", Map.of()),
            new LocaleEntry("tournament.commands.startdesc", "Tournament.Help Start Description", Map.of()),
            new LocaleEntry("tournament.commands.stop", "Tournament.Help Stop", Map.of()),
            new LocaleEntry("tournament.commands.top", "Tournament.Help Top", Map.of()));

    private LegacyLocaleMigration() {
    }

    public static boolean migrate(Path legacyLocalePath, Path localePath, InputStream bundledLegacyDefaults,
                                  InputStream bundledLocaleDefaults) throws IOException {
        if (!Files.isRegularFile(legacyLocalePath) || !Files.isRegularFile(localePath)
                || bundledLegacyDefaults == null || bundledLocaleDefaults == null) {
            return false;
        }

        YamlConfiguration legacy = load(legacyLocalePath);
        YamlConfiguration legacyDefaults = load(bundledLegacyDefaults);
        YamlConfiguration current = load(localePath);
        YamlConfiguration currentDefaults = load(bundledLocaleDefaults);
        if (current.getBoolean(MIGRATION_MARKER)) {
            return false;
        }

        boolean changed = false;
        for (LocaleEntry entry : ENTRIES) {
            String legacyValue = legacy.getString(entry.legacyPath());
            String defaultLegacyValue = legacyDefaults.getString(entry.legacyPath());
            String currentValue = current.getString(entry.currentPath());
            String defaultCurrentValue = currentDefaults.getString(entry.currentPath());
            if (legacyValue == null || defaultLegacyValue == null || legacyValue.equals(defaultLegacyValue)
                    || currentValue == null || !currentValue.equals(defaultCurrentValue)) {
                continue;
            }
            current.set(entry.currentPath(), convert(legacyValue, entry.placeholders()));
            changed = true;
        }
        if (!changed) {
            return false;
        }

        current.set(MIGRATION_MARKER, true);
        createBackup(localePath);
        Path temporaryPath = Files.createTempFile(localePath.getParent(), "ultimatefishing-lang-", ".yml.tmp");
        try {
            Files.writeString(temporaryPath, current.saveToString(), StandardCharsets.UTF_8);
            replaceFile(temporaryPath, localePath);
        } finally {
            Files.deleteIfExists(temporaryPath);
        }
        return true;
    }

    private static YamlConfiguration load(Path path) {
        return YamlConfiguration.loadConfiguration(path.toFile());
    }

    private static YamlConfiguration load(InputStream stream) throws IOException {
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    private static String convert(String legacy, Map<String, String> placeholders) {
        String converted = MiniMessage.miniMessage().serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(legacy));
        for (Map.Entry<String, String> placeholder : placeholders.entrySet()) {
            converted = converted.replace("%" + placeholder.getKey() + "%", "<" + placeholder.getValue() + ">");
        }
        return converted;
    }

    private static void createBackup(Path localePath) throws IOException {
        Path backup = localePath.resolveSibling(localePath.getFileName() + ".legacy-locale-backup");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = localePath.resolveSibling(localePath.getFileName() + ".legacy-locale-backup-" + suffix++);
        }
        Files.copy(localePath, backup);
    }

    private static void replaceFile(Path temporaryPath, Path localePath) throws IOException {
        try {
            Files.move(temporaryPath, localePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporaryPath, localePath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private record LocaleEntry(String legacyPath, String currentPath, Map<String, String> placeholders) {
    }
}

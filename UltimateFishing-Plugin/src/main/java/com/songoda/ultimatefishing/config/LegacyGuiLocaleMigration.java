package com.songoda.ultimatefishing.config;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.ConfigurationSection;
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

public final class LegacyGuiLocaleMigration {
    private static final String MARKER = "Migration.Legacy Locale Imported";
    private static final List<GuiLocaleEntry> ENTRIES = List.of(
            new GuiLocaleEntry("interface.sell.title", "sell.yml", "Title", Map.of()),
            new GuiLocaleEntry("interface.sell.prices", "sell.yml", "Items.Price List.Name", Map.of()),
            new GuiLocaleEntry("interface.sell.sellfor", "sell.yml", "Items.Sell All.Lore.0", Map.of("price", "price")),
            new GuiLocaleEntry("interface.sell.accessbaitshop", "sell.yml", "Items.Bait Shop.Name", Map.of()),
            new GuiLocaleEntry("interface.bait.title", "bait-shop.yml", "Title", Map.of()),
            new GuiLocaleEntry("interface.bait.buyfor", "bait-shop.yml", "Items.Bait Entry.Lore.0", Map.of("price", "price")),
            new GuiLocaleEntry("interface.general.back", "bait-shop.yml", "Items.Back.Name", Map.of()),
            new GuiLocaleEntry("interface.leaderboard.title", "leaderboard.yml", "Title", Map.of()),
            new GuiLocaleEntry("interface.leaderboard.weight", "leaderboard.yml", "Items.Rarity Weights.Name", Map.of()),
            new GuiLocaleEntry("interface.leaderboard.name", "leaderboard.yml", "Items.Entry.Name", Map.of("place", "position", "name", "username", "score", "score")),
            new GuiLocaleEntry("interface.leaderboard.item", "leaderboard.yml", "Items.Rarity Catch Entry.Name", Map.of("type", "rarity", "amount", "amount")),
            new GuiLocaleEntry("interface.general.back", "leaderboard.yml", "Items.Previous Page.Name", Map.of()),
            new GuiLocaleEntry("interface.general.next", "leaderboard.yml", "Items.Next Page.Name", Map.of()));

    private LegacyGuiLocaleMigration() {
    }

    public static boolean migrate(Path legacyLocalePath, Path guiDirectory, InputStream bundledLegacyDefaults,
                                  Map<String, InputStream> bundledGuiDefaults) throws IOException {
        if (!Files.isRegularFile(legacyLocalePath) || bundledLegacyDefaults == null) {
            return false;
        }

        YamlConfiguration legacy = load(legacyLocalePath);
        YamlConfiguration legacyDefaults = load(bundledLegacyDefaults);
        boolean changed = false;
        for (String guiFile : ENTRIES.stream().map(GuiLocaleEntry::guiFile).distinct().toList()) {
            Path guiPath = guiDirectory.resolve(guiFile);
            InputStream bundledDefault = bundledGuiDefaults.get(guiFile);
            if (!Files.isRegularFile(guiPath) || bundledDefault == null) {
                continue;
            }
            YamlConfiguration gui = load(guiPath);
            YamlConfiguration guiDefaults = load(bundledDefault);
            if (gui.getBoolean(MARKER)) {
                continue;
            }

            boolean guiChanged = false;
            for (GuiLocaleEntry entry : ENTRIES) {
                if (!entry.guiFile().equals(guiFile)) {
                    continue;
                }
                String legacyValue = legacy.getString(entry.legacyPath());
                String defaultLegacyValue = legacyDefaults.getString(entry.legacyPath());
                String currentValue = readString(gui, entry.configPath());
                String defaultCurrentValue = readString(guiDefaults, entry.configPath());
                if (legacyValue == null || defaultLegacyValue == null || legacyValue.equals(defaultLegacyValue)
                        || currentValue == null || !currentValue.equals(defaultCurrentValue)) {
                    continue;
                }
                writeString(gui, entry.configPath(), convert(legacyValue, entry.placeholders()));
                guiChanged = true;
            }
            if (guiChanged) {
                gui.set(MARKER, true);
                backup(guiPath);
                writeAtomically(guiPath, gui.saveToString());
                changed = true;
            }
        }
        return changed;
    }

    private static YamlConfiguration load(Path path) {
        return YamlConfiguration.loadConfiguration(path.toFile());
    }

    private static YamlConfiguration load(InputStream stream) throws IOException {
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    private static String readString(ConfigurationSection section, String path) {
        Object value = section;
        for (String part : path.split("\\.")) {
            if (value instanceof ConfigurationSection currentSection) {
                value = currentSection.get(part);
            } else if (value instanceof List<?> list) {
                int index = Integer.parseInt(part);
                value = index < 0 || index >= list.size() ? null : list.get(index);
            } else {
                return null;
            }
        }
        return value instanceof String string ? string : null;
    }

    private static void writeString(YamlConfiguration config, String path, String value) {
        String[] parts = path.split("\\.");
        String lastPart = parts[parts.length - 1];
        String parentPath = String.join(".", java.util.Arrays.copyOf(parts, parts.length - 1));
        if (parts.length > 1 && config.get(parentPath) instanceof List<?> currentList) {
            int index = Integer.parseInt(lastPart);
            if (index < 0 || index >= currentList.size()) {
                return;
            }
            List<Object> updated = new java.util.ArrayList<>(currentList);
            updated.set(index, value);
            config.set(parentPath, updated);
            return;
        }
        config.set(path, value);
    }

    private static String convert(String legacy, Map<String, String> placeholders) {
        String converted = MiniMessage.miniMessage().serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(legacy));
        for (Map.Entry<String, String> placeholder : placeholders.entrySet()) {
            converted = converted.replace("%" + placeholder.getKey() + "%", "<" + placeholder.getValue() + ">");
        }
        return converted;
    }

    private static void backup(Path path) throws IOException {
        Path backup = path.resolveSibling(path.getFileName() + ".legacy-locale-backup");
        int suffix = 1;
        while (Files.exists(backup)) {
            backup = path.resolveSibling(path.getFileName() + ".legacy-locale-backup-" + suffix++);
        }
        Files.copy(path, backup);
    }

    private static void writeAtomically(Path path, String contents) throws IOException {
        Path temporaryPath = Files.createTempFile(path.getParent(), "ultimatefishing-gui-locale-", ".yml.tmp");
        try {
            Files.writeString(temporaryPath, contents, StandardCharsets.UTF_8);
            try {
                Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryPath, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryPath);
        }
    }

    private record GuiLocaleEntry(String legacyPath, String guiFile, String configPath,
                                  Map<String, String> placeholders) {
    }
}

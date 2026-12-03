package com.songoda.ultimatefishing.gui;

import com.songoda.core.gui.Gui;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import com.songoda.ultimatefishing.config.gui.GuiItemConfig;
import com.songoda.ultimatefishing.config.gui.SettingsGuiConfig;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public final class GUISettings {
    @Inject
    private UltimateFishingConfig settings;
    @Inject
    private SettingsGuiConfig settingsGuiConfig;
    @Inject
    private UltimateFishing plugin;

    private static Object getValue(UltimateFishingConfig settings, String action) {
        if (action == null) {
            return null;
        }
        if (action.toUpperCase(Locale.ROOT).startsWith("AFK_MOB:")) {
            String mob = action.substring("AFK_MOB:".length()).toUpperCase(Locale.ROOT);
            return settings.getAfkMobs().stream().anyMatch(configured -> configured.equalsIgnoreCase(mob));
        }
        return switch (action.toUpperCase(Locale.ROOT)) {
            case "CRITICAL_CHANCE" -> settings.getCriticalChance();
            case "CRITICAL_COOLDOWN" -> settings.getCriticalCooldown();
            case "CRITICAL_CAST_EXPIRE" -> settings.isCriticalCastExpire();
            case "CRITICAL_DROP_MULTIPLIER" -> settings.getCriticalDropMultiplier();
            case "BELL_ON_BITE" -> settings.isBellOnBite();
            case "FISH_RARITY" -> settings.isFishRarity();
            case "NO_BAIT_NO_RARITY" -> settings.isNoBaitNoRarity();
            case "BAIT_DISPLAY_NAME" -> settings.isBaitOnRodWithDisplayName();
            case "BAIT_LORE" -> settings.isBaitOnRodWithLore();
            case "BAIT_ENCHANTS" -> settings.isBaitOnRodWithEnchants();
            case "AFK_CHALLENGES" -> settings.isAfkChallenges();
            case "AFK_TRIGGER" -> settings.getAfkTrigger();
            case "ECONOMY_PROVIDER" -> settings.getEconomy();
            default -> null;
        };
    }

    private static boolean apply(UltimateFishingConfig settings, String action, int direction) {
        if (action == null) {
            return false;
        }
        if (action.toUpperCase(Locale.ROOT).startsWith("AFK_MOB:")) {
            String mob = action.substring("AFK_MOB:".length()).toUpperCase(Locale.ROOT);
            List<String> mobs = new ArrayList<>(settings.getAfkMobs());
            if (!mobs.removeIf(configured -> configured.equalsIgnoreCase(mob))) {
                mobs.add(mob);
            }
            settings.setAfkMobs(mobs);
            return true;
        }
        switch (action.toUpperCase(Locale.ROOT)) {
            case "CRITICAL_CHANCE" ->
                    settings.setCriticalChance(Math.max(0, Math.min(100, settings.getCriticalChance() + direction)));
            case "CRITICAL_COOLDOWN" ->
                    settings.setCriticalCooldown(Math.max(1, settings.getCriticalCooldown() + direction));
            case "CRITICAL_CAST_EXPIRE" -> settings.setCriticalCastExpire(!settings.isCriticalCastExpire());
            case "CRITICAL_DROP_MULTIPLIER" ->
                    settings.setCriticalDropMultiplier(Math.max(1, settings.getCriticalDropMultiplier() + direction));
            case "BELL_ON_BITE" -> settings.setBellOnBite(!settings.isBellOnBite());
            case "FISH_RARITY" -> settings.setFishRarity(!settings.isFishRarity());
            case "NO_BAIT_NO_RARITY" -> settings.setNoBaitNoRarity(!settings.isNoBaitNoRarity());
            case "BAIT_DISPLAY_NAME" -> settings.setBaitOnRodWithDisplayName(!settings.isBaitOnRodWithDisplayName());
            case "BAIT_LORE" -> settings.setBaitOnRodWithLore(!settings.isBaitOnRodWithLore());
            case "BAIT_ENCHANTS" -> settings.setBaitOnRodWithEnchants(!settings.isBaitOnRodWithEnchants());
            case "AFK_CHALLENGES" -> settings.setAfkChallenges(!settings.isAfkChallenges());
            case "AFK_TRIGGER" -> settings.setAfkTrigger(Math.max(1, settings.getAfkTrigger() + direction));
            case "ECONOMY_PROVIDER" -> {
                List<String> providers = List.of("Vault", "Reserve", "PlayerPoints");
                int current = providers.indexOf(settings.getEconomy());
                settings.setEconomy(providers.get(Math.floorMod(current + direction, providers.size())));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static MiniMessagePlaceholder valuePlaceholder(Object value) {
        if (value instanceof Boolean enabled) {
            return new MiniMessagePlaceholder("value", Lang.getComponent(enabled ? "GUI.Settings.Enabled" : "GUI.Settings.Disabled"));
        }
        if (value instanceof Number number) {
            return new MiniMessagePlaceholder("value", number);
        }
        return new MiniMessagePlaceholder("value", value == null ? "" : String.valueOf(value));
    }

    public void open(Player player) {
        FoliaScheduler.runForEntity(plugin, player, () -> openOwned(player), () -> {
        });
    }

    private void openOwned(Player player) {
        var config = settingsGuiConfig;
        Gui gui = new Gui(AdventureUtils.formatComponent(config.getTitle()), Math.max(1, Math.min(6, config.getRows())));
        Material filler = FishingGuiItems.material(config.getFiller(), Material.GRAY_STAINED_GLASS_PANE);
        if (!filler.isAir()) {
            gui.fillBorder(new ItemStack(filler));
        }

        for (Map.Entry<String, GuiItemConfig> configured : config.getItems().entrySet()) {
            GuiItemConfig itemSettings = configured.getValue();
            if (!FishingGuiItems.visible(itemSettings, player)) {
                continue;
            }
            String action = itemSettings.getAction();
            Object value = getValue(settings, action);
            boolean enabled = value instanceof Boolean bool && bool;
            Material material = value instanceof Boolean && !enabled
                    ? FishingGuiItems.material(itemSettings.getOffMaterial(), FishingGuiItems.material(itemSettings.getMaterial(), Material.BARRIER))
                    : FishingGuiItems.material(itemSettings.getMaterial(), Material.BARRIER);
            ItemStack icon = FishingGuiItems.buildWithMaterial(itemSettings, material,
                    valuePlaceholder(value),
                    new MiniMessagePlaceholder("status", Lang.getComponent(enabled ? "GUI.Settings.Enabled" : "GUI.Settings.Disabled")));
            gui.addItem(icon, (event, holder, guiItem) -> {
                event.setCancelled(true);
                if (!FishingGuiItems.visible(itemSettings, player)) {
                    return;
                }
                String selectedAction = FishingGuiItems.action(itemSettings, event);
                synchronized (settings) {
                    if (!apply(settings, selectedAction, event.isRightClick() ? -1 : 1)) {
                        return;
                    }
                    ConfigurationContainer.getInstance().saveConfig(settings);
                }
                Lang.send(player, "GUI.Settings Saved");
                open(player);
            }, itemSettings.getX(), itemSettings.getY());
        }
        gui.show(player);
    }
}

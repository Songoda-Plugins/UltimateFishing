package com.songoda.ultimatefishing.gui;

import com.songoda.ultimatefishing.config.gui.GuiItemConfig;
import com.songoda.core.vortexcore.gui.ItemStackBuilder;
import com.songoda.core.vortexcore.gui.Gui;
import com.songoda.core.vortexcore.text.MiniMessagePlaceholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import java.util.Locale;

final class FishingGuiItems {

    private FishingGuiItems() {
    }

    static Material material(String value, Material fallback) {
        Material material = value == null ? null : Material.matchMaterial(value);
        return material == null ? fallback : material;
    }

    static ItemStack build(GuiItemConfig settings, Material fallback, MiniMessagePlaceholder... placeholders) {
        return buildWithMaterial(settings, material(settings.getMaterial(), fallback), placeholders);
    }

    static ItemStack buildWithMaterial(GuiItemConfig settings, Material material, MiniMessagePlaceholder... placeholders) {
        ItemStackBuilder builder = new ItemStackBuilder().setType(material);
        if (settings.getName() != null) {
            builder.setDisplayName(settings.getName(), placeholders);
        }
        if (settings.getLore() != null) {
            builder.setLore(settings.getLore(), placeholders);
        }
        return builder.build();
    }

    static boolean visible(GuiItemConfig settings, Player player) {
        if (settings == null) {
            return false;
        }
        String condition = settings.getCondition();
        if (condition == null || condition.isBlank() || condition.equalsIgnoreCase("TRUE")) {
            return true;
        }
        if (condition.toUpperCase(Locale.ROOT).startsWith("PERMISSION:")) {
            return player.hasPermission(condition.substring("PERMISSION:".length()));
        }
        if (condition.toUpperCase(Locale.ROOT).startsWith("!PERMISSION:")) {
            return !player.hasPermission(condition.substring("!PERMISSION:".length()));
        }
        return false;
    }

    static void fillCorners(Gui gui, int rows, String configuredMaterial) {
        Material material = material(configuredMaterial, Material.AIR);
        if (material.isAir()) {
            return;
        }
        for (int y : new int[]{0, rows - 1}) {
            for (int x : new int[]{0, 1, 7, 8}) {
                gui.addItem(new ItemStack(material), (event, holder, item) -> event.setCancelled(true), x, y);
            }
        }
        for (int y : new int[]{1, rows - 2}) {
            if (y < 0 || y >= rows) {
                continue;
            }
            for (int x : new int[]{0, 8}) {
                gui.addItem(new ItemStack(material), (event, holder, item) -> event.setCancelled(true), x, y);
            }
        }
    }

    static String action(GuiItemConfig settings, InventoryClickEvent event) {
        if (event.getClick() == ClickType.LEFT) {
            return settings.getLeftAction() == null ? settings.getAction() : settings.getLeftAction();
        }
        if (event.getClick() == ClickType.RIGHT) {
            return settings.getRightAction() == null ? settings.getAction() : settings.getRightAction();
        }
        return null;
    }
}

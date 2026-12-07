package com.songoda.ultimatefishing.bait;

import com.songoda.core.compatibility.EnchantmentResolver;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class BaitImpl implements Bait {
    private static final String UNSET = "UNSET";
    private static final String BAIT_LORE = "bait_lore";
    private final UltimateFishingConfig settings;
    private final BaitManager baitManager;
    private final String bait;
    private final String color;
    private final List<Rarity> target;
    private final Material material;
    private final double sellPrice;
    private final int uses;
    private final double chanceBonus;
    private final double criticalChance;
    private final boolean enchanted;

    public BaitImpl(String bait,
                    String color,
                    Material material,
                    double sellPrice,
                    int uses,
                    List<Rarity> target,
                    double chanceBonus,
                    boolean enchanted,
                    double criticalChance,
                    UltimateFishingConfig settings,
                    BaitManager baitManager) {
        this.settings = settings;
        this.baitManager = baitManager;
        this.bait = bait;
        this.color = color;
        this.material = material == null ? Material.STRING : material;
        this.sellPrice = sellPrice;
        this.uses = Math.max(1, uses);
        this.target = List.copyOf(target);
        this.chanceBonus = chanceBonus;
        this.enchanted = enchanted;
        this.criticalChance = criticalChance;
    }

    private static void set(ItemStack item, String key, String value) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey("ultimatefishing", key), PersistentDataType.STRING, value);
        item.setItemMeta(meta);
    }

    private static void set(ItemStack item, String key, int value) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey("ultimatefishing", key), PersistentDataType.INTEGER, value);
        item.setItemMeta(meta);
    }

    private static String get(ItemStack item, String key) {
        ItemMeta meta = item.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer().get(new NamespacedKey("ultimatefishing", key), PersistentDataType.STRING);
    }

    private static int getInt(ItemStack item, String key, int fallback) {
        ItemMeta meta = item.getItemMeta();
        Integer value = meta == null ? null : meta.getPersistentDataContainer().get(new NamespacedKey("ultimatefishing", key), PersistentDataType.INTEGER);
        return value == null ? fallback : value;
    }

    private Component baitLore(int used, int max) {
        return AdventureUtils.formatComponent("&" + color + Lang.getString("Items.Baited Rod Lore", "Items.Baited Rod Lore"),
                new MiniMessagePlaceholder("bait", bait),
                new MiniMessagePlaceholder("remaining", max - used),
                new MiniMessagePlaceholder("max", max)).decoration(TextDecoration.ITALIC, false);
    }

    private static String loreSignature(Component line) {
        return AdventureUtils.convertToJson(line.compact());
    }

    private void removePreviousBaitLore(ItemStack item, List<Component> lore, String previousBait,
                                        LegacyBaitMetadata.Metadata legacy, int used, int max) {
        if (legacy != null && legacy.hiddenRodLore() && !lore.isEmpty()) {
            lore.remove(0); // LegacyBaitMetadata found the hidden bait tag on this line.
        }
        if (previousBait == null || UNSET.equalsIgnoreCase(previousBait)) {
            return;
        }

        String previousLore = get(item, BAIT_LORE);
        if (previousLore == null && bait.equalsIgnoreCase(previousBait)) {
            // Older v4 builds didn't record which line they wrote.
            previousLore = loreSignature(baitLore(used, max));
        }
        if (previousLore != null) {
            for (int i = 0; i < lore.size(); i++) {
                if (previousLore.equals(loreSignature(lore.get(i)))) {
                    lore.remove(i);
                    return;
                }
            }
        }
    }

    private void updateRod(ItemStack item, ItemMeta meta, List<Component> lore, int used, int max) {
        Component newLore = null;
        if (used < max) {
            newLore = baitLore(used, max);
            lore.add(0, newLore);
        }
        meta.lore(lore.isEmpty() ? null : lore);
        NamespacedKey loreKey = new NamespacedKey("ultimatefishing", BAIT_LORE);
        if (newLore == null) {
            meta.getPersistentDataContainer().remove(loreKey);
        } else {
            meta.getPersistentDataContainer().set(loreKey, PersistentDataType.STRING, loreSignature(newLore));
        }
        item.setItemMeta(meta);
        set(item, "bait", newLore == null ? UNSET : bait);
        set(item, "uses", newLore == null ? 0 : used);
        set(item, "max", newLore == null ? 0 : max);
    }


    public @NotNull ItemStack asItemStack(int amount) {
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        AdventureUtils.formatItemName(item, "&" + color + Lang.getString("Items.Bait Name"),
                new MiniMessagePlaceholder("bait", bait));
        AdventureUtils.formatItemLore(item, List.of(Lang.getString("Items.Bait Lore")));
        if (enchanted) {
            ItemMeta meta = item.getItemMeta();
            Enchantment glow = EnchantmentResolver.resolve("luck_of_the_sea");
            if (glow != null) {
                meta.addEnchant(glow, 1, true);
            }
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        set(item, "bait", bait);
        return item;
    }

    public @NotNull ItemStack asItemStack() {
        return asItemStack(1);
    }

    public ItemStack applyBait(ItemStack item) {
        if (item == null || item.getType() != Material.FISHING_ROD) {
            return null;
        }
        item = item.clone();
        Bait existing = baitManager.getBait(item);
        ItemMeta meta = item.getItemMeta();
        if (meta == null || (!settings.isBaitOnRodWithDisplayName() && meta.hasDisplayName())
                || (!settings.isBaitOnRodWithEnchants() && meta.hasEnchants())) {
            return null;
        }
        if (existing != null && !existing.getBait().equalsIgnoreCase(bait)) {
            return null;
        }
        String previousBait = get(item, "bait");
        LegacyBaitMetadata.Metadata legacy = previousBait == null ? LegacyBaitMetadata.read(item) : null;
        int used = legacy == null ? getInt(item, "uses", 0) : Math.max(0, legacy.used());
        int max = legacy == null ? getInt(item, "max", 0) : Math.max(0, legacy.maximum());
        List<Component> existingLore = meta.lore();
        List<Component> lore = existingLore == null ? new ArrayList<>() : new ArrayList<>(existingLore);
        removePreviousBaitLore(item, lore, previousBait, legacy, used, max);
        if (!settings.isBaitOnRodWithLore() && !lore.isEmpty()) {
            return null;
        }
        updateRod(item, meta, lore, used, max + uses);
        return item;
    }

    public ItemStack use(ItemStack item) {
        if (item == null) {
            return null;
        }
        String previousBait = get(item, "bait");
        LegacyBaitMetadata.Metadata legacy = previousBait == null ? LegacyBaitMetadata.read(item) : null;
        if (!bait.equalsIgnoreCase(legacy == null ? previousBait : legacy.bait())) {
            return item;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        int used = legacy == null ? getInt(item, "uses", 0) : Math.max(0, legacy.used());
        int max = legacy == null ? getInt(item, "max", uses) : Math.max(0, legacy.maximum());
        List<Component> existingLore = meta.lore();
        List<Component> lore = existingLore == null ? new ArrayList<>() : new ArrayList<>(existingLore);
        removePreviousBaitLore(item, lore, previousBait, legacy, used, max);
        updateRod(item, meta, lore, used + 1, max);
        return item;
    }


    public @NotNull String getBait() {
        return bait;
    }

    public @NotNull String getColor() {
        return color;
    }

    public @NotNull Material getMaterial() {
        return material;
    }

    public double getSellPrice() {
        return sellPrice;
    }

    public int getUses() {
        return uses;
    }

    public @NotNull List<Rarity> getTarget() {
        return target;
    }

    public double getChanceBonus() {
        return chanceBonus;
    }

    public double getCriticalChance() {
        return criticalChance;
    }

    public boolean isEnchanted() {
        return enchanted;
    }
}

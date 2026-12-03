package com.songoda.ultimatefishing.bait;

import com.songoda.core.compatibility.EnchantmentResolver;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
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

    private boolean migrateLegacyRodMetadata(ItemStack item) {
        if (get(item, "bait") != null) {
            return bait.equalsIgnoreCase(get(item, "bait"));
        }
        LegacyBaitMetadata.Metadata legacy = LegacyBaitMetadata.read(item);
        if (legacy == null || !bait.equalsIgnoreCase(legacy.bait())) {
            return false;
        }
        if (legacy.hiddenRodLore()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasLore() && !meta.getLore().isEmpty()) {
                List<String> lore = new ArrayList<>(meta.getLore());
                lore.remove(0);
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
        }
        set(item, "bait", bait);
        set(item, "uses", Math.max(0, legacy.used()));
        set(item, "max", Math.max(0, legacy.maximum()));
        return true;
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
        if (meta != null && ((!settings.isBaitOnRodWithDisplayName() && meta.hasDisplayName())
                || (!settings.isBaitOnRodWithEnchants() && meta.hasEnchants()))) {
            return null;
        }
        int baitLoreLines = existing == null ? 0 : 1;
        if (meta != null && !settings.isBaitOnRodWithLore() && meta.hasLore() && meta.getLore().size() > baitLoreLines) {
            return null;
        }
        if (existing != null && !existing.getBait().equalsIgnoreCase(bait)) {
            return null;
        }
        LegacyBaitMetadata.Metadata legacy = get(item, "bait") == null ? LegacyBaitMetadata.read(item) : null;
        int used = legacy == null ? getInt(item, "uses", 0) : Math.max(0, legacy.used());
        int max = (legacy == null ? getInt(item, "max", 0) : Math.max(0, legacy.maximum())) + uses;
        List<String> lore = meta == null || !meta.hasLore() ? new ArrayList<>() : new ArrayList<>(meta.getLore());
        if (!lore.isEmpty() && (get(item, "bait") != null || (legacy != null && legacy.hiddenRodLore()))) {
            lore.remove(0);
        }
        lore.add(0, "&" + color + Lang.getString("Items.Baited Rod Lore"));
        AdventureUtils.formatItemLore(item, lore,
                new MiniMessagePlaceholder("bait", bait),
                new MiniMessagePlaceholder("remaining", max - used),
                new MiniMessagePlaceholder("max", max));
        set(item, "bait", bait);
        set(item, "uses", used);
        set(item, "max", max);
        return item;
    }

    public ItemStack use(ItemStack item) {
        if (item == null || !migrateLegacyRodMetadata(item)) {
            return item;
        }
        int used = getInt(item, "uses", 0) + 1;
        int max = getInt(item, "max", uses);
        if (used < max) {
            set(item, "uses", used);
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasLore() && !meta.getLore().isEmpty()) {
                List<String> lore = new ArrayList<>(meta.getLore());
                lore.set(0, "&" + color + Lang.getString("Items.Baited Rod Lore"));
                AdventureUtils.formatItemLore(item, lore,
                        new MiniMessagePlaceholder("bait", bait),
                        new MiniMessagePlaceholder("remaining", max - used),
                        new MiniMessagePlaceholder("max", max));
            }
            return item;
        }
        set(item, "bait", UNSET);
        set(item, "uses", 0);
        set(item, "max", 0);
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasLore() && !meta.getLore().isEmpty()) {
            List<String> lore = new ArrayList<>(meta.getLore());
            lore.remove(0);
            AdventureUtils.formatItemLore(item, lore);
        }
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

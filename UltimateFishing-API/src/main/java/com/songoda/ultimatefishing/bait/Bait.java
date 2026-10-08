package com.songoda.ultimatefishing.bait;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import com.songoda.ultimatefishing.rarity.Rarity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Public Bait contract. Bukkit inputs must be accessed on their owning thread. */
public interface Bait {

    /** Creates configured bait items. */
    @NotNull ItemStack asItemStack(int amount);

    /** Creates one bait item. */
    @NotNull ItemStack asItemStack();

    /** Attaches bait to an eligible rod, preserving its metadata. */
    @Nullable ItemStack applyBait(@Nullable ItemStack item);

    /** Consumes one bait use on a matching rod. */
    @Nullable ItemStack use(@Nullable ItemStack item);

    /** Returns the bait identifier. */
    @NotNull String getBait();

    /** Returns the configured color. */
    @NotNull String getColor();

    /** Returns the bait material. */
    @NotNull Material getMaterial();

    /** Updates the bait material. */
    void setMaterial(@NotNull Material material);

    /** Returns the purchase price. */
    double getSellPrice();

    /** Updates the purchase price. */
    void setSellPrice(double sellPrice);

    /** Returns available uses per item. */
    int getUses();

    /** Updates uses per item. */
    void setUses(int uses);

    /** Returns target rarities. */
    @NotNull List<Rarity> getTarget();

    /** Returns the chance bonus. */
    double getChanceBonus();

    /** Updates the chance bonus. */
    void setChanceBonus(double chanceBonus);

    /** Returns critical-cast chance. */
    double getCriticalChance();

    /** Updates critical-cast chance. */
    void setCriticalChance(double criticalChance);

    /** Checks the configured visual enchantment. */
    boolean isEnchanted();
}

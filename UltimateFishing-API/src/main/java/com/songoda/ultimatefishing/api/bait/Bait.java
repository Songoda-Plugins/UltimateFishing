package com.songoda.ultimatefishing.api.bait;

import com.songoda.ultimatefishing.api.rarity.Rarity;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public Bait contract. Bukkit inputs must be accessed on their owning thread.
 * Configured bait instances are immutable from the API surface.
 */
public interface Bait {

    /**
     * Creates configured bait items.
     */
    @NotNull ItemStack asItemStack(int amount);

    /**
     * Creates one bait item.
     */
    @NotNull ItemStack asItemStack();

    /**
     * Attaches bait to an eligible rod, preserving its metadata.
     */
    @Nullable ItemStack applyBait(@Nullable ItemStack item);

    /**
     * Consumes one bait use on a matching rod.
     */
    @Nullable ItemStack use(@Nullable ItemStack item);

    /**
     * Returns the bait identifier.
     */
    @NotNull String getBait();

    /**
     * Returns the configured color.
     */
    @NotNull String getColor();

    /**
     * Returns the bait material.
     */
    @NotNull Material getMaterial();

    /**
     * Returns the purchase price.
     */
    double getSellPrice();

    /**
     * Returns available uses per item.
     */
    int getUses();

    /**
     * Returns target rarities.
     */
    @NotNull List<Rarity> getTarget();

    /**
     * Returns the chance bonus.
     */
    double getChanceBonus();

    /**
     * Returns critical-cast chance.
     */
    double getCriticalChance();

    /**
     * Checks the configured visual enchantment.
     */
    boolean isEnchanted();
}

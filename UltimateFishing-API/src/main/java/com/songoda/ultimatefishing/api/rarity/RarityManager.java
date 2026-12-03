package com.songoda.ultimatefishing.api.rarity;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public RarityManager contract. Bukkit inputs must be accessed on their owning thread.
 */
public interface RarityManager {

    /**
     * Atomically replaces configured rarities.
     */
    void replaceRarities(@NotNull List<Rarity> rarities);

    /**
     * Registers a rarity.
     */
    boolean addRarity(@NotNull Rarity rarity);

    /**
     * Returns the current rarity snapshot.
     */
    @NotNull List<Rarity> getRarities();

    /**
     * Returns rarities permitted for the player.
     */
    @NotNull List<Rarity> getRarities(@NotNull Player player);

    /**
     * Checks a configured rarity identifier.
     */
    boolean isRarity(@NotNull String target);

    /**
     * Looks up a rarity identifier.
     */
    @Nullable Rarity getRarity(@NotNull String target);

    /**
     * Reads rarity metadata or legacy lore.
     */
    @Nullable Rarity getRarity(@Nullable ItemStack item);

    /**
     * Values marked fish in an owned inventory.
     */
    double calculateTotalValue(@NotNull Inventory inventory);
}

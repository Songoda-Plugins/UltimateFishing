package com.songoda.ultimatefishing.api.lootables;

import com.songoda.ultimatefishing.api.bait.Bait;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public LootablesManager contract. Bukkit inputs must be accessed on their owning thread.
 */
public interface LootablesManager {

    /**
     * Reloads configured legacy loot tables.
     */
    void load();

    /**
     * Rolls configured loot and records rarity catches.
     */
    @NotNull List<Drop> getDrops(@NotNull Player player, @NotNull ItemStack rod, @Nullable Bait bait);
}

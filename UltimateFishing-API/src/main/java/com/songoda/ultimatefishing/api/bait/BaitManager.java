package com.songoda.ultimatefishing.api.bait;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public BaitManager contract. Bukkit inputs must be accessed on their owning thread.
 */
public interface BaitManager {

    /**
     * Atomically replaces configured baits.
     */
    void replaceBaits(@NotNull List<Bait> baits);

    /**
     * Registers a bait.
     */
    boolean addBait(@NotNull Bait bait);

    /**
     * Returns the current bait snapshot.
     */
    @NotNull List<Bait> getBaits();

    /**
     * Looks up a bait identifier.
     */
    @Nullable Bait getBait(@NotNull String bait);

    /**
     * Reads active bait metadata without mutating the item.
     * Legacy bait tags are recognized but not converted here.
     */
    @Nullable Bait getBait(@Nullable ItemStack item);
}

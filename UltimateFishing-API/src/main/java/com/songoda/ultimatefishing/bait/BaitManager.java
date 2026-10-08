package com.songoda.ultimatefishing.bait;

import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Public BaitManager contract. Bukkit inputs must be accessed on their owning thread. */
public interface BaitManager {

    /** Atomically replaces configured baits. */
    void replaceBaits(@NotNull List<Bait> baits);

    /** Registers a bait. */
    boolean addBait(@NotNull Bait bait);

    /** Returns the current bait snapshot. */
    @NotNull List<Bait> getBaits();

    /** Looks up a bait identifier. */
    @Nullable Bait getBait(@NotNull String bait);

    /** Reads active bait metadata. */
    @Nullable Bait getBait(@Nullable ItemStack item);
}

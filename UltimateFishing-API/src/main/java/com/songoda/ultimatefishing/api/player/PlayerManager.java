package com.songoda.ultimatefishing.api.player;

import com.songoda.ultimatefishing.api.rarity.Rarity;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Public PlayerManager contract. Bukkit inputs must be accessed on their owning thread.
 */
public interface PlayerManager {

    /**
     * Loads backed-up player data and legacy migrations at startup.
     */
    void load();

    /**
     * Gets or creates player statistics.
     */
    @NotNull FishingPlayer getPlayer(@NotNull Player player);

    /**
     * Returns registered statistic objects.
     */
    @NotNull List<FishingPlayer> getPlayers();

    /**
     * Registers player statistics.
     */
    void addPlayer(@NotNull FishingPlayer player);

    /**
     * Records and persists a rarity catch.
     */
    void recordCatch(@NotNull Player player, @NotNull Rarity rarity);

    /**
     * Resets and persists player statistics.
     */
    void resetPlayer(@NotNull OfflinePlayer player);

    /**
     * Persists the current statistics.
     */
    void save();
}

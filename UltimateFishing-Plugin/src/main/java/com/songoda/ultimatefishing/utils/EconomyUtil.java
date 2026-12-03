package com.songoda.ultimatefishing.utils;

import com.songoda.core.hooks.plugin.playerpoints.PlayerPointsHook;
import com.songoda.core.hooks.plugin.playerpoints.PlayerPointsWrapper;
import com.songoda.core.hooks.plugin.reserve.ReserveHook;
import com.songoda.core.hooks.plugin.reserve.ReserveWrapper;
import com.songoda.core.hooks.plugin.vault.EconomyHook;
import com.songoda.core.hooks.plugin.vault.EconomyWrapper;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Component
public final class EconomyUtil {

    @Inject
    private UltimateFishingConfig settings;


    /**
     * Withdraws the configured economy amount from a player.
     *
     * @param player the player account
     * @param amount the amount to withdraw
     * @return true when the configured provider completes the transaction
     */
    public boolean withdraw(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            return false;
        }
        try {
            return switch (provider()) {
                case "PLAYERPOINTS" -> playerPoints()
                        .map(economy -> economy.withdraw(player.getUniqueId(), points(amount)))
                        .orElse(false);
                case "RESERVE" -> reserve()
                        .map(economy -> economy.withdraw(player.getUniqueId(), BigDecimal.valueOf(amount)))
                        .orElse(false);
                case "VAULT" -> vault()
                        .map(economy -> economy.withdraw(player, amount))
                        .orElse(false);
                default -> false;
            };
        } catch (RuntimeException | LinkageError exception) {
            return false;
        }
    }

    /**
     * Deposits the configured economy amount to a player.
     *
     * @param player the player account
     * @param amount the amount to deposit
     * @return true when the configured provider completes the transaction
     */
    public boolean deposit(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            return false;
        }
        try {
            return switch (provider()) {
                case "PLAYERPOINTS" -> playerPoints()
                        .map(economy -> economy.deposit(player.getUniqueId(), points(amount)))
                        .orElse(false);
                case "RESERVE" -> reserve()
                        .map(economy -> economy.deposit(player.getUniqueId(), BigDecimal.valueOf(amount)))
                        .orElse(false);
                case "VAULT" -> vault()
                        .map(economy -> economy.deposit(player, amount))
                        .orElse(false);
                default -> false;
            };
        } catch (RuntimeException | LinkageError exception) {
            return false;
        }
    }

    /**
     * Checks whether a player has the configured economy amount.
     *
     * @param player the player account
     * @param amount the amount to check
     * @return true when the player has enough funds
     */
    public boolean has(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            return false;
        }
        try {
            return switch (provider()) {
                case "PLAYERPOINTS" -> playerPoints()
                        .map(economy -> economy.has(player.getUniqueId(), points(amount)))
                        .orElse(false);
                case "RESERVE" -> reserve()
                        .map(economy -> economy.has(player.getUniqueId(), BigDecimal.valueOf(amount)))
                        .orElse(false);
                case "VAULT" -> vault()
                        .map(economy -> economy.has(player, amount))
                        .orElse(false);
                default -> false;
            };
        } catch (RuntimeException | LinkageError exception) {
            return false;
        }
    }

    /**
     * Formats the amount using the configured UltimateFishing locale.
     *
     * @param amount the amount to format
     * @return the localized amount
     */
    public String format(double amount) {
        return Lang.getString("General.Economy Format").replace("<cost>", String.valueOf(amount));
    }

    private Optional<PlayerPointsWrapper> playerPoints() {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlayerPoints")) {
            return Optional.empty();
        }
        return PlayerPointsHook.getEconomy();
    }

    private Optional<ReserveWrapper> reserve() {
        if (!Bukkit.getPluginManager().isPluginEnabled("Reserve")) {
            return Optional.empty();
        }
        return ReserveHook.getEconomy();
    }

    private Optional<EconomyWrapper> vault() {
        return EconomyHook.getEconomy();
    }

    private String provider() {
        String configured = settings.getEconomy();
        return configured == null ? "" : configured.trim().toUpperCase(Locale.ROOT);
    }

    private int points(double amount) {
        return Math.toIntExact((long) Math.ceil(amount));
    }

}

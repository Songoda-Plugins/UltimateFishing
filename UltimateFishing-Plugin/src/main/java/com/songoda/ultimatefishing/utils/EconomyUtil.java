package com.songoda.ultimatefishing.utils;

import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import com.songoda.core.vortexcore.text.lang.Lang;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.UUID;

@Component
public final class EconomyUtil {

    @Inject private UltimateFishingConfig settings;


    public boolean withdraw(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            return false;
        }
        String provider = provider();
        try {
            return switch (provider) {
                case "PlayerPoints" -> (boolean) invoke(playerPointsApi(), "take", UUID.class, int.class,
                        player.getUniqueId(), points(amount));
                case "Reserve" -> (boolean) invoke(reserveEconomy(), "removeHoldings", UUID.class, BigDecimal.class,
                        player.getUniqueId(), BigDecimal.valueOf(amount));
                default -> vaultTransaction("withdrawPlayer", player, amount);
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            return false;
        }
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            return false;
        }
        String provider = provider();
        try {
            return switch (provider) {
                case "PlayerPoints" -> (boolean) invoke(playerPointsApi(), "give", UUID.class, int.class,
                        player.getUniqueId(), points(amount));
                case "Reserve" -> (boolean) invoke(reserveEconomy(), "addHoldings", UUID.class, BigDecimal.class,
                        player.getUniqueId(), BigDecimal.valueOf(amount));
                default -> vaultTransaction("depositPlayer", player, amount);
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            return false;
        }
    }

    public boolean has(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            return false;
        }
        String provider = provider();
        try {
            return switch (provider) {
                case "PlayerPoints" -> ((Number) invoke(playerPointsApi(), "look", UUID.class, player.getUniqueId())).intValue()
                        >= points(amount);
                case "Reserve" -> (boolean) invoke(reserveEconomy(), "hasHoldings", UUID.class, BigDecimal.class,
                        player.getUniqueId(), BigDecimal.valueOf(amount));
                default -> {
                    Object economy = vaultEconomy();
                    yield economy != null && (boolean) invoke(economy, "has", OfflinePlayer.class, double.class, player, amount);
                }
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            return false;
        }
    }

    public String format(double amount) {
        return Lang.getString("General.Economy Format").replace("<cost>", String.valueOf(amount));
    }

    private boolean vaultTransaction(String methodName, OfflinePlayer player, double amount)
            throws ReflectiveOperationException {
        Object economy = vaultEconomy();
        if (economy == null) {
            return false;
        }
        Object response = invoke(economy, methodName, OfflinePlayer.class, double.class, player, amount);
        return response != null && (boolean) invoke(response, "transactionSuccess");
    }

    private Object vaultEconomy() throws ReflectiveOperationException {
        Class<?> economyType = Class.forName("net.milkbowl.vault.economy.Economy");
        Object registration = Bukkit.getServicesManager().getRegistration(economyType);
        return registration == null ? null : invoke(registration, "getProvider");
    }

    private Object playerPointsApi() throws ReflectiveOperationException {
        return invoke(plugin("PlayerPoints"), "getAPI");
    }

    private Object reserveEconomy() throws ReflectiveOperationException {
        Object reserve = invokeStatic(pluginClass("Reserve", "net.tnemc.core.Reserve"), "instance");
        if (!(boolean) invoke(reserve, "economyProvided")) {
            throw new IllegalStateException("Reserve does not currently provide an economy");
        }
        return invoke(reserve, "economy");
    }

    private String provider() {
        String configured = settings.getEconomy();
        if ("PlayerPoints".equalsIgnoreCase(configured)) {
            return "PlayerPoints";
        }
        if ("Reserve".equalsIgnoreCase(configured)) {
            return "Reserve";
        }
        return "Vault";
    }

    private Plugin plugin(String name) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(name);
        if (plugin == null || !plugin.isEnabled()) {
            throw new IllegalStateException(name + " is unavailable");
        }
        return plugin;
    }

    private Class<?> pluginClass(String pluginName, String className) throws ClassNotFoundException {
        return Class.forName(className, true, plugin(pluginName).getClass().getClassLoader());
    }

    private int points(double amount) {
        return Math.toIntExact((long) Math.ceil(amount));
    }

    private Object invokeStatic(Class<?> type, String methodName) throws ReflectiveOperationException {
        return type.getMethod(methodName).invoke(null);
    }

    private Object invoke(Object target, String methodName) throws ReflectiveOperationException {
        return target.getClass().getMethod(methodName).invoke(target);
    }

    private Object invoke(Object target, String methodName, Class<?> parameterType, Object argument)
            throws ReflectiveOperationException {
        return target.getClass().getMethod(methodName, parameterType).invoke(target, argument);
    }

    private Object invoke(Object target, String methodName, Class<?> firstType, Class<?> secondType,
                                  Object firstArgument, Object secondArgument) throws ReflectiveOperationException {
        Method method = target.getClass().getMethod(methodName, firstType, secondType);
        return method.invoke(target, firstArgument, secondArgument);
    }
}

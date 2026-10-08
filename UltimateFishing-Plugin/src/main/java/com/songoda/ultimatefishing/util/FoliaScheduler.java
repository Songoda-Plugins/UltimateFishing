package com.songoda.ultimatefishing.util;

import com.songoda.core.vortexcore.compatibility.folia.SchedulerUtils;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;

public final class FoliaScheduler {

    private FoliaScheduler() {
    }

    public static void runAtLocation(Plugin plugin, Location location, Runnable action) {
        SchedulerUtils.runLocationTask(plugin, location, action);
    }

    public static void runForEntity(Plugin plugin, Entity entity, Runnable action, Runnable retired) {
        entity.getScheduler().run(plugin, task -> action.run(), retired);
    }

    public static ScheduledTask runForEntityTimer(Plugin plugin, Entity entity, Consumer<ScheduledTask> action,
                                                   Runnable retired, long initialDelay, long period) {
        return entity.getScheduler().runAtFixedRate(plugin, action, retired, Math.max(1L, initialDelay), Math.max(1L, period));
    }

    public static void runGlobal(Plugin plugin, Runnable action) {
        SchedulerUtils.runTask(plugin, action);
    }

    public static ScheduledTask runGlobalTimer(Plugin plugin, Consumer<ScheduledTask> action,
                                                long initialDelay, long period) {
        return Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, action, Math.max(1L, initialDelay), Math.max(1L, period));
    }

    public static ScheduledTask runGlobalLater(Plugin plugin, Runnable action, long delay) {
        return Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> action.run(), Math.max(1L, delay));
    }
}

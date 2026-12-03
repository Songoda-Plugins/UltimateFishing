package com.songoda.ultimatefishing.util;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.compatibility.folia.SchedulerTask;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

public final class FoliaScheduler {

    private FoliaScheduler() {
    }

    public static void runAtLocation(Plugin plugin, Location location, Runnable action) {
        SchedulerUtils.runLocationTask(plugin, location, action);
    }

    public static void runForEntity(Plugin plugin, Entity entity, Runnable action, Runnable retired) {
        SchedulerUtils.runEntityTask(plugin, entity, action, retired);
    }

    public static SchedulerTask runForEntityTimer(Plugin plugin, Entity entity, Runnable action,
                                                  Runnable retired, long initialDelay, long period) {
        return SchedulerUtils.runEntityTaskTimer(plugin, entity, action, retired,
                Math.max(1L, initialDelay), Math.max(1L, period));
    }

    public static void runGlobal(Plugin plugin, Runnable action) {
        SchedulerUtils.runTask(plugin, action);
    }

    public static SchedulerTask runGlobalTimer(Plugin plugin, Runnable action,
                                               long initialDelay, long period) {
        return SchedulerUtils.runTaskTimer(plugin, action, Math.max(1L, initialDelay), Math.max(1L, period));
    }

    public static SchedulerTask runGlobalLater(Plugin plugin, Runnable action, long delay) {
        return SchedulerUtils.runTaskLater(plugin, action, Math.max(1L, delay));
    }

    public static void cancel(SchedulerTask task) {
        SchedulerUtils.cancelTask(task);
    }
}

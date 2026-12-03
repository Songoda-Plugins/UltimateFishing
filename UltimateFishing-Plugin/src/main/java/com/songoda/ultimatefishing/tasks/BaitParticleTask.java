package com.songoda.ultimatefishing.tasks;

import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.core.compatibility.folia.SchedulerTask;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public final class BaitParticleTask {
    private static final Particle SPLASH_PARTICLE = resolveSplashParticle();
    private final Map<UUID, ActiveBaitTask> activeBait = new ConcurrentHashMap<>();
    @Inject
    private UltimateFishing plugin;

    public void shutdown() {
        activeBait.values().forEach(activeTask -> {
            if (activeTask.task != null) {
                FoliaScheduler.cancel(activeTask.task);
            }
        });
        activeBait.clear();
    }

    public void addBait(Bait bait, Entity entity) {
        if (bait == null || entity == null) {
            return;
        }
        UUID entityId = entity.getUniqueId();
        ActiveBaitTask activeTask = new ActiveBaitTask();
        ActiveBaitTask previous = activeBait.put(entityId, activeTask);
        if (previous != null && previous.task != null) {
            FoliaScheduler.cancel(previous.task);
        }
        SchedulerTask task = FoliaScheduler.runForEntityTimer(plugin, entity, () -> {
            if (!entity.isValid()) {
                FoliaScheduler.cancel(activeTask.task);
                activeBait.remove(entityId, activeTask);
                return;
            }
            entity.getWorld().spawnParticle(SPLASH_PARTICLE, entity.getLocation(), 2, .05, .05, .05, .01);
        }, () -> activeBait.remove(entityId, activeTask), 0L, 5L);
        if (task == null) {
            activeBait.remove(entityId, activeTask);
            return;
        }
        activeTask.task = task;
        if (activeBait.get(entityId) != activeTask) {
            FoliaScheduler.cancel(task);
        }
    }

    private static final class ActiveBaitTask {
        private volatile SchedulerTask task;
    }

    private static Particle resolveSplashParticle() {
        try {
            return Particle.valueOf("SPLASH");
        } catch (IllegalArgumentException ignored) {
            return Particle.valueOf("WATER_SPLASH");
        }
    }
}

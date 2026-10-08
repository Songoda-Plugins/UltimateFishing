package com.songoda.ultimatefishing.tasks;

import com.songoda.ultimatefishing.bait.Bait;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import com.songoda.ultimatefishing.UltimateFishing;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public final class BaitParticleTask {
    private final Map<UUID, ActiveBaitTask> activeBait = new ConcurrentHashMap<>();
    @Inject private UltimateFishing plugin;

    public void shutdown() {
        activeBait.values().forEach(activeTask -> {
            if (activeTask.task != null) {
                activeTask.task.cancel();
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
            previous.task.cancel();
        }
        ScheduledTask task = FoliaScheduler.runForEntityTimer(plugin, entity, scheduledTask -> {
            if (!entity.isValid()) {
                scheduledTask.cancel();
                activeBait.remove(entityId, activeTask);
                return;
            }
            entity.getWorld().spawnParticle(Particle.SPLASH, entity.getLocation(), 2, .05, .05, .05, .01);
        }, () -> activeBait.remove(entityId, activeTask), 0L, 5L);
        if (task == null) {
            activeBait.remove(entityId, activeTask);
            return;
        }
        activeTask.task = task;
        if (activeBait.get(entityId) != activeTask) {
            task.cancel();
        }
    }

    private static final class ActiveBaitTask {
        private volatile ScheduledTask task;
    }
}

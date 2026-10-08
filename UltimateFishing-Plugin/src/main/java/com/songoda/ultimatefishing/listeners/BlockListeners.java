package com.songoda.ultimatefishing.listeners;

import com.songoda.ultimatefishing.bait.BaitManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.core.vortexcore.vinject.annotation.RegisterListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

@RegisterListener
public final class BlockListeners implements Listener {
    @Inject private BaitManager baitManager;
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (baitManager.getBait(event.getItemInHand()) != null) {
            event.setCancelled(true);
        }
    }
}

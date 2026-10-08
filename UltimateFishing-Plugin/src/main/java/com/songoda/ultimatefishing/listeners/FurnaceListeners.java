package com.songoda.ultimatefishing.listeners;

import com.songoda.ultimatefishing.utils.FishUtils;
import com.songoda.core.vortexcore.vinject.annotation.RegisterListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.FurnaceSmeltEvent;

@RegisterListener
public final class FurnaceListeners implements Listener {
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(FurnaceSmeltEvent event) {
        if (FishUtils.isFish(event.getSource()) && event.getSource().hasItemMeta()
                && event.getSource().getItemMeta().hasLore()) {
            event.getResult().setItemMeta(event.getSource().getItemMeta());
        }
    }
}

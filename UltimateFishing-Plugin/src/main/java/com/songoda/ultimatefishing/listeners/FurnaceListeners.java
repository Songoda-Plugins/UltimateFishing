package com.songoda.ultimatefishing.listeners;

import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatefishing.utils.FishUtils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

@RegisterListener
public final class FurnaceListeners implements Listener {
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(FurnaceSmeltEvent event) {
        ItemStack source = event.getSource();
        if (!FishUtils.isFish(source) || !source.hasItemMeta()) {
            return;
        }
        ItemMeta meta = source.getItemMeta();
        if (meta != null && meta.hasLore()) {
            event.getResult().setItemMeta(meta);
        }
    }
}

package com.songoda.ultimatefishing.listeners;

import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

@RegisterListener
public final class InventoryListeners implements Listener {
    @Inject
    private BaitManager baitManager;

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == null || (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT)) {
            return;
        }
        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();
        if (cursor == null || current == null || cursor.getType() == Material.FISHING_ROD
                || current.getType() != Material.FISHING_ROD) {
            return;
        }
        Bait bait = baitManager.getBait(cursor);
        if (bait == null) {
            return;
        }
        ItemStack result = bait.applyBait(current);
        if (result == null) {
            return;
        }
        event.setCancelled(true);
        ItemStack remainingBait = cursor.clone();
        remainingBait.setAmount(cursor.getAmount() - 1);
        event.setCurrentItem(result);
        event.getWhoClicked().setItemOnCursor(remainingBait.getAmount() > 0 ? remainingBait : null);
    }
}

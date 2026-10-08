package com.songoda.ultimatefishing.listeners;

import com.songoda.ultimatefishing.rarity.RarityManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.ultimatefishing.rarity.Rarity;
import com.songoda.ultimatefishing.utils.FishUtils;
import com.songoda.core.vortexcore.vinject.annotation.RegisterListener;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;

@RegisterListener
public final class EntityListeners implements Listener {
    @Inject private RarityManager rarityManager;
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.getFoodLevel() > event.getFoodLevel()) {
            return;
        }
        ItemStack held = event.getItem();
        Rarity rarity = rarityManager.getRarity(held);
        if (rarity != null && !FishUtils.isRaw(held)) {
            event.setFoodLevel(event.getFoodLevel() + rarity.getExtraHealth());
        }
    }
}

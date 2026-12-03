package com.songoda.ultimatefishing.listeners;

import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.utils.FishUtils;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.inventory.ItemStack;

@RegisterListener
public final class EntityListeners implements Listener {
    @Inject
    private RarityManager rarityManager;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.getFoodLevel() > event.getFoodLevel()) {
            return;
        }
        ItemStack held = event.getItem();
        Rarity rarity = rarityManager.getRarity(held);
        if (rarity != null && !FishUtils.isRaw(held)) {
            event.setFoodLevel(Math.max(0, Math.min(20, event.getFoodLevel() + rarity.extraHealth())));
        }
    }
}

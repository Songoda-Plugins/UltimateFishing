package com.songoda.ultimatefishing.rarity;

import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.utils.FishUtils;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public final class RarityManagerImpl implements RarityManager {

    @Inject
    private UltimateFishing plugin;
    private volatile List<Rarity> registeredRarities = List.of();

    public synchronized void replaceRarities(@NotNull List<Rarity> rarities) {
        registeredRarities = List.copyOf(rarities);
    }

    public synchronized boolean addRarity(@NotNull Rarity rarity) {
        List<Rarity> updated = new ArrayList<>(registeredRarities);
        updated.add(rarity);
        registeredRarities = List.copyOf(updated);
        return true;
    }

    public @NotNull List<Rarity> getRarities() {
        return registeredRarities;
    }

    public @NotNull List<Rarity> getRarities(@NotNull Player player) {
        return registeredRarities.stream().filter(rarity -> player == null || player.hasPermission("ultimatefishing.fish." + rarity.rarity().toLowerCase(Locale.ROOT))).toList();
    }

    public boolean isRarity(@NotNull String target) {
        return getRarity(target) != null;
    }

    public Rarity getRarity(@NotNull String target) {
        return registeredRarities.stream().filter(rarity -> rarity.rarity().equalsIgnoreCase(target)).findFirst().orElse(null);
    }

    public double calculateTotalValue(@NotNull Inventory inventory) {
        ItemStack[] contents = inventory instanceof PlayerInventory playerInventory
                ? playerInventory.getStorageContents()
                : inventory.getContents();
        double total = 0;
        for (ItemStack item : contents) {
            Rarity rarity = getRarity(item);
            if (rarity != null) {
                total += rarity.sellPrice() * item.getAmount();
            }
        }
        return total;
    }

    public Rarity getRarity(ItemStack item) {
        if (item == null || !FishUtils.isFish(item) || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        String key = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "rarity"), PersistentDataType.STRING);
        if (key != null) return getRarity(key);
        if (meta.hasLore() && !meta.getLore().isEmpty()) {
            String line = org.bukkit.ChatColor.stripColor(meta.getLore().get(0));
            for (Rarity rarity : registeredRarities) if (line.equalsIgnoreCase(rarity.rarity())) return rarity;
        }
        return null;
    }
}

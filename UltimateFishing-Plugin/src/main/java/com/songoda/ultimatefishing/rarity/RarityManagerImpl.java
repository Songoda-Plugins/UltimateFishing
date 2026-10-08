package com.songoda.ultimatefishing.rarity;

import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.utils.FishUtils;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public final class RarityManagerImpl implements RarityManager {
    @Inject private UltimateFishing plugin;
    private volatile List<Rarity> registeredRarities = List.of();

    public synchronized void replaceRarities(List<Rarity> rarities) {
        registeredRarities = List.copyOf(rarities);
    }
    public synchronized boolean addRarity(Rarity rarity) {
        List<Rarity> updated = new ArrayList<>(registeredRarities);
        updated.add(rarity);
        registeredRarities = List.copyOf(updated);
        return true;
    }
    public List<Rarity> getRarities() { return registeredRarities; }
    public List<Rarity> getRarities(Player player) {
        return registeredRarities.stream().filter(rarity -> player == null || player.hasPermission("ultimatefishing.fish." + rarity.getRarity().toLowerCase(Locale.ROOT))).toList();
    }
    public boolean isRarity(String target) { return getRarity(target) != null; }
    public Rarity getRarity(String target) {
        return registeredRarities.stream().filter(rarity -> rarity.getRarity().equalsIgnoreCase(target)).findFirst().orElse(null);
    }
    public double calculateTotalValue(Inventory inventory) {
        double total = 0;
        for (ItemStack item : inventory.getContents()) {
            Rarity rarity = getRarity(item);
            if (rarity != null) {
                total += rarity.getSellPrice() * item.getAmount();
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
            for (Rarity rarity : registeredRarities) if (line.equalsIgnoreCase(rarity.getRarity())) return rarity;
        }
        return null;
    }
}

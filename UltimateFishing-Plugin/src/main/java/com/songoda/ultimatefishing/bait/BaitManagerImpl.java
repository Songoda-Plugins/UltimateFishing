package com.songoda.ultimatefishing.bait;

import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.ultimatefishing.UltimateFishing;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

@Component
public final class BaitManagerImpl implements BaitManager {
    @Inject private UltimateFishing plugin;
    private volatile List<Bait> registeredBaits = List.of();

    public synchronized void replaceBaits(List<Bait> baits) {
        registeredBaits = List.copyOf(baits);
    }

    public synchronized boolean addBait(Bait bait) {
        List<Bait> updated = new ArrayList<>(registeredBaits);
        updated.add(bait);
        registeredBaits = List.copyOf(updated);
        return true;
    }
    public List<Bait> getBaits() { return registeredBaits; }
    public Bait getBait(String bait) {
        return registeredBaits.stream().filter(value -> value.getBait().equalsIgnoreCase(bait)).findFirst().orElse(null);
    }

    public Bait getBait(ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0 || item.getType() == Material.ARMOR_STAND) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        String name = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "bait"), PersistentDataType.STRING);
        if (name == null) {
            LegacyBaitMetadata.Metadata legacy = LegacyBaitMetadata.read(item);
            if (legacy != null && getBait(legacy.bait()) != null) {
                name = legacy.bait();
                meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "bait"), PersistentDataType.STRING, name);
                if (item.getType() == Material.FISHING_ROD) {
                    meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "uses"), PersistentDataType.INTEGER, Math.max(0, legacy.used()));
                    meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "max"), PersistentDataType.INTEGER, Math.max(0, legacy.maximum()));
                    if (legacy.hiddenRodLore() && meta.hasLore()) {
                        List<String> lore = new ArrayList<>(meta.getLore());
                        lore.remove(0);
                        meta.setLore(lore);
                    }
                }
                item.setItemMeta(meta);
            }
        }
        return name == null || name.equalsIgnoreCase("UNSET") ? null : getBait(name);
    }
}

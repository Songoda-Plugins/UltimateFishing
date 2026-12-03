package com.songoda.ultimatefishing.bait;

import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

@Component
public final class BaitManagerImpl implements BaitManager {

    @Inject
    private UltimateFishing plugin;
    private volatile List<Bait> registeredBaits = List.of();

    public synchronized void replaceBaits(@NotNull List<Bait> baits) {
        registeredBaits = List.copyOf(baits);
    }

    public synchronized boolean addBait(@NotNull Bait bait) {
        List<Bait> updated = new ArrayList<>(registeredBaits);
        updated.add(bait);
        registeredBaits = List.copyOf(updated);
        return true;
    }

    public @NotNull List<Bait> getBaits() {
        return registeredBaits;
    }

    public Bait getBait(@NotNull String bait) {
        return registeredBaits.stream().filter(value -> value.getBait().equalsIgnoreCase(bait)).findFirst().orElse(null);
    }

    public Bait getBait(ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0 || item.getType() == Material.ARMOR_STAND) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }

        String name = meta.getPersistentDataContainer().get(new NamespacedKey(plugin, "bait"), PersistentDataType.STRING);
        if (name == null) {
            LegacyBaitMetadata.Metadata legacy = LegacyBaitMetadata.read(item);
            if (legacy != null) {
                name = legacy.bait();
            }
        }
        return name == null || name.equalsIgnoreCase("UNSET") ? null : getBait(name);
    }
}

package com.songoda.ultimatefishing.gui;

import com.songoda.ultimatefishing.config.gui.BaitShopGuiConfig;
import com.songoda.ultimatefishing.bait.BaitManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.bait.Bait;
import com.songoda.ultimatefishing.config.gui.GuiItemConfig;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.core.vortexcore.gui.Gui;
import com.songoda.core.vortexcore.text.AdventureUtils;
import com.songoda.core.vortexcore.text.MiniMessagePlaceholder;
import com.songoda.core.vortexcore.text.lang.Lang;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

@Component
public final class GUIBaitShop {
    @Inject private EconomyUtil economyUtil;
    @Inject private BaitManager baitManager;
    @Inject private BaitShopGuiConfig baitShopGuiConfig;
    @Inject private UltimateFishing plugin;

    public void open(Player player) {
        open(player, null);
    }

    public void open(Player player, Runnable onBack) {
        FoliaScheduler.runForEntity(plugin, player, () -> openOwned(player, onBack), () -> { });
    }

    private void openOwned(Player player, Runnable onBack) {
        var config = baitShopGuiConfig;
        int rows = Math.max(1, Math.min(6, config.getRows()));
        Gui gui = new Gui(AdventureUtils.formatComponent(config.getTitle()), rows);
        Material filler = FishingGuiItems.material(config.getFiller(), Material.BLUE_STAINED_GLASS_PANE);
        if (!filler.isAir()) {
            gui.fillBorder(new ItemStack(filler));
        }
        FishingGuiItems.fillCorners(gui, rows, config.getCornerFiller());
        GuiItemConfig entry = config.getItems().get("Bait Entry");
        if (!FishingGuiItems.visible(entry, player)) {
            plugin.getLogger().warning("The Bait Entry item is missing from gui/bait-shop.yml");
            gui.show(player);
            return;
        }
        int slot = entry.getY() * 9 + entry.getX();
        for (Bait bait : baitManager.getBaits()) {
            while (slot < rows * 9 && reservedSlot(slot, rows, entry, config.getItems())) {
                slot++;
            }
            if (slot >= rows * 9) {
                break;
            }
            int x = slot % 9;
            int y = slot / 9;
            ItemStack icon = FishingGuiItems.build(entry, bait.getMaterial(),
                    new MiniMessagePlaceholder("bait", bait.getBait()),
                    new MiniMessagePlaceholder("price", economyUtil.format(bait.getSellPrice())));
            gui.addItem(icon, (event, holder, item) -> {
                event.setCancelled(true);
                if (!FishingGuiItems.visible(entry, player) || !"BUY_BAIT".equalsIgnoreCase(FishingGuiItems.action(entry, event))) {
                    return;
                }
                if (!economyUtil.has(player, bait.getSellPrice()) || !economyUtil.withdraw(player, bait.getSellPrice())) {
                    Lang.sendPrefixed(player, "GUI.Cannot Afford");
                    return;
                }
                player.getInventory().addItem(bait.asItemStack()).values().forEach(leftover ->
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            }, x, y);
            slot++;
        }
        for (Map.Entry<String, GuiItemConfig> configured : config.getItems().entrySet()) {
            GuiItemConfig item = configured.getValue();
            if (!FishingGuiItems.visible(item, player)) {
                continue;
            }
            String action = item.getAction();
            if (item == entry || "BAIT_ENTRY".equalsIgnoreCase(action)) {
                continue;
            }
            if ("BACK_TO_SELL".equalsIgnoreCase(action)) {
                if (onBack == null) {
                    continue;
                }
                gui.addItem(FishingGuiItems.build(item, Material.ARROW), (event, holder, guiItem) -> {
                    event.setCancelled(true);
                    if (FishingGuiItems.visible(item, player) && "BACK_TO_SELL".equalsIgnoreCase(FishingGuiItems.action(item, event))) {
                        onBack.run();
                    }
                }, item.getX(), item.getY());
                continue;
            }
            gui.addItem(FishingGuiItems.build(item, Material.BARRIER), (event, holder, guiItem) -> event.setCancelled(true),
                    item.getX(), item.getY());
        }
        gui.show(player);
    }

    private static boolean reservedSlot(int slot, int rows, GuiItemConfig entry, Map<String, GuiItemConfig> items) {
        if (slot % 9 == 0 || slot % 9 == 8 || slot / 9 == 0 || slot / 9 == rows - 1) {
            return true;
        }
        return items.values().stream().anyMatch(item -> item != entry && slot == item.getX() + item.getY() * 9);
    }
}

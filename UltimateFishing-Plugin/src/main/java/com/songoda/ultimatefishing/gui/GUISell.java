package com.songoda.ultimatefishing.gui;

import com.songoda.core.gui.Gui;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.config.gui.GuiItemConfig;
import com.songoda.ultimatefishing.config.gui.SellGuiConfig;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.core.compatibility.folia.SchedulerTask;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@net.vortexdevelopment.vinject.annotation.component.Component
public final class GUISell {
    @Inject
    private EconomyUtil economyUtil;
    @Inject
    private RarityManager rarityManager;
    @Inject
    private SellGuiConfig sellGuiConfig;
    @Inject
    private UltimateFishing plugin;
    @Inject
    private GUIBaitShop baitShopGui;

    private static ItemStack transferToInput(Inventory inventory, ItemStack source, int rows, Map<String, GuiItemConfig> items) {
        if (source == null || source.getType().isAir()) {
            return source;
        }
        ItemStack remaining = source.clone();
        for (int pass = 0; pass < 2; pass++) {
            for (int slot = 0; slot < inventory.getSize() && remaining.getAmount() > 0; slot++) {
                if (!isInputSlot(slot, rows, items)) {
                    continue;
                }
                ItemStack existing = inventory.getItem(slot);
                boolean empty = existing == null || existing.getType().isAir();
                if ((pass == 0 && (empty || !existing.isSimilar(remaining))) || (pass == 1 && !empty)) {
                    continue;
                }
                int capacity = Math.min(inventory.getMaxStackSize(), remaining.getMaxStackSize()) - (empty ? 0 : existing.getAmount());
                int amount = Math.min(Math.max(0, capacity), remaining.getAmount());
                if (amount > 0) {
                    ItemStack updated = empty ? remaining.clone() : existing.clone();
                    updated.setAmount((empty ? 0 : existing.getAmount()) + amount);
                    inventory.setItem(slot, updated);
                    remaining.setAmount(remaining.getAmount() - amount);
                }
            }
        }
        return remaining.getAmount() == 0 ? null : remaining;
    }

    private static boolean isInputSlot(int slot, int rows, Map<String, GuiItemConfig> items) {
        int x = slot % 9;
        int y = slot / 9;
        if (y == 0 || y >= rows - 1 || x == 0 || x == 8) {
            return false;
        }
        return items.values().stream().noneMatch(item -> item.getY() * 9 + item.getX() == slot);
    }

    public void open(Player player) {
        FoliaScheduler.runForEntity(plugin, player, () -> openOwned(player), () -> {
        });
    }

    private void openOwned(Player player) {
        var config = sellGuiConfig;
        Gui gui = new Gui(AdventureUtils.formatComponent(config.getTitle()), Math.max(1, Math.min(6, config.getRows()))).setCancelClick(false);
        int rows = Math.max(1, Math.min(6, config.getRows()));
        Material filler = FishingGuiItems.material(config.getFiller(), Material.LIGHT_BLUE_STAINED_GLASS_PANE);
        if (!filler.isAir()) {
            gui.fillBorder(new ItemStack(filler));
        }
        FishingGuiItems.fillCorners(gui, rows, config.getCornerFiller());
        gui.setOnGlobalClick(event -> {
            if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
                event.setCancelled(true);
                return;
            }
            if (event.getRawSlot() >= 0 && event.getRawSlot() < rows * 9 && !isInputSlot(event.getRawSlot(), rows, config.getItems())) {
                event.setCancelled(true);
            }
            if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && event.getRawSlot() >= rows * 9) {
                event.setCancelled(true);
                ItemStack remaining = transferToInput(gui.getInventory(), event.getCurrentItem(), rows, config.getItems());
                event.setCurrentItem(remaining);
            }
        });
        gui.setOnTopDrag(event -> {
            if (event.getRawSlots().stream().anyMatch(slot -> slot < rows * 9 && !isInputSlot(slot, rows, config.getItems()))) {
                event.setCancelled(true);
            }
        });
        SchedulerTask[] updateTask = new SchedulerTask[1];
        for (Map.Entry<String, GuiItemConfig> configured : config.getItems().entrySet()) {
            GuiItemConfig itemSettings = configured.getValue();
            if (!FishingGuiItems.visible(itemSettings, player)) {
                continue;
            }
            String action = itemSettings.getAction();
            if ("BAIT_SHOP".equalsIgnoreCase(action) && !player.hasPermission("ultimatefishing.baitshop")) {
                continue;
            }
            ItemStack icon = "PRICE_LIST".equalsIgnoreCase(action)
                    ? createPriceList(plugin, itemSettings)
                    : buildSellButton(itemSettings, Material.BARRIER, 0);
            gui.addItem(icon, (event, holder, item) -> {
                event.setCancelled(true);
                if (!FishingGuiItems.visible(itemSettings, player)) {
                    return;
                }
                String selectedAction = FishingGuiItems.action(itemSettings, event);
                if ("BAIT_SHOP".equalsIgnoreCase(selectedAction) && player.hasPermission("ultimatefishing.baitshop")) {
                    event.setCancelled(true);
                    baitShopGui.open(player, () -> open(player));
                    return;
                }
                if (!"SELL_ALL".equalsIgnoreCase(selectedAction)) {
                    event.setCancelled(true);
                    return;
                }
                event.setCancelled(true);
                double total = inputValue(gui.getInventory(), rows, config.getItems());
                if (total <= 0 || !economyUtil.deposit(player, total)) {
                    Lang.sendPrefixed(player, "Events.Sell Failed");
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    return;
                }
                for (int i = 0; i < gui.getInventory().getSize(); i++) {
                    if (isInputSlot(i, rows, config.getItems()) && rarityManager.getRarity(gui.getInventory().getItem(i)) != null) {
                        gui.getInventory().setItem(i, null);
                    }
                }
                Lang.send(player, "Events.Sell Success", new MiniMessagePlaceholder("total", economyUtil.format(total)));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, 1.0f, 1.0f);
                FoliaScheduler.runForEntity(plugin, player, player::closeInventory, () -> {
                });
            }, itemSettings.getX(), itemSettings.getY());
        }
        updateTask[0] = FoliaScheduler.runForEntityTimer(plugin, player,
                () -> updateSellButton(gui, config.getItems(), config.getItems().values().stream()
                        .filter(item -> "SELL_ALL".equalsIgnoreCase(item.getAction())).findFirst().orElse(null)),
                () -> {
                }, 7L, 7L);
        gui.setOnClose(event -> {
            if (updateTask[0] != null) {
                FoliaScheduler.cancel(updateTask[0]);
            }
            for (int i = 0; i < gui.getInventory().getSize(); i++) {
                if (!isInputSlot(i, rows, config.getItems())) {
                    continue;
                }
                ItemStack stack = gui.getInventory().getItem(i);
                if (stack != null) {
                    gui.getInventory().setItem(i, null);
                    Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
                    for (ItemStack item : overflow.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), item);
                    }
                }
            }
        });
        gui.show(player);
    }

    private ItemStack createPriceList(UltimateFishing plugin, GuiItemConfig settings) {
        ItemStack item = FishingGuiItems.build(settings, Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        for (var rarity : rarityManager.getRarities()) {
            ChatColor color = rarity.color().isEmpty() ? ChatColor.WHITE : ChatColor.getByChar(rarity.color().charAt(0));
            String colorName = color == null ? "white" : color.name().toLowerCase(Locale.ROOT);
            Component rarityName = AdventureUtils.formatComponent("<" + colorName + "><bold>" + rarity.rarity());
            lore.add(Lang.getComponent("GUI.Sell Price Entry",
                    new MiniMessagePlaceholder("rarity", rarityName),
                    new MiniMessagePlaceholder("price", economyUtil.format(rarity.sellPrice()))));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack buildSellButton(GuiItemConfig settings, Material fallback, double total) {
        return FishingGuiItems.build(settings, fallback,
                new MiniMessagePlaceholder("price", economyUtil.format(total)));
    }

    private void updateSellButton(Gui gui, Map<String, GuiItemConfig> items, GuiItemConfig settings) {
        if (settings == null) {
            return;
        }
        int slot = settings.getY() * 9 + settings.getX();
        gui.getInventory().setItem(slot, buildSellButton(settings, Material.BARRIER,
                inputValue(gui.getInventory(), gui.getInventory().getSize() / 9, items)));
    }

    private double inputValue(Inventory inventory, int rows, Map<String, GuiItemConfig> items) {
        double total = 0;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (isInputSlot(slot, rows, items)) {
                ItemStack stack = inventory.getItem(slot);
                var rarity = rarityManager.getRarity(stack);
                if (rarity != null) {
                    total += stack.getAmount() * rarity.sellPrice();
                }
            }
        }
        return total;
    }
}

package com.songoda.ultimatefishing.gui;

import com.songoda.core.gui.Gui;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.player.FishingPlayer;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.config.gui.GuiItemConfig;
import com.songoda.ultimatefishing.config.gui.LeaderboardGuiConfig;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import net.kyori.adventure.text.Component;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@net.vortexdevelopment.vinject.annotation.component.Component
public final class GUILeaderboard {
    @Inject
    private RarityManager rarityManager;
    @Inject
    private PlayerManager playerManager;
    @Inject
    private LeaderboardGuiConfig leaderboardGuiConfig;
    @Inject
    private UltimateFishing plugin;

    private static List<Component> itemLore(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
    }

    private static void setItemLore(ItemStack item, List<Component> lore) {
        ItemMeta meta = item.getItemMeta();
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    public void open(Player player) {
        FoliaScheduler.runForEntity(plugin, player, () -> openOwned(player), () -> {
        });
    }

    private void openOwned(Player player) {
        openOwned(player, 0);
    }

    private void openOwned(Player player, int requestedPage) {
        var config = leaderboardGuiConfig;
        int rows = Math.max(3, Math.min(6, config.getRows()));
        Gui gui = new Gui(AdventureUtils.formatComponent(config.getTitle()), rows);
        Material filler = FishingGuiItems.material(config.getFiller(), Material.BLUE_STAINED_GLASS_PANE);
        if (!filler.isAir()) {
            gui.fillBorder(new ItemStack(filler));
        }
        FishingGuiItems.fillCorners(gui, rows, config.getCornerFiller());
        GuiItemConfig previous = config.getItems().get("Previous Page");
        GuiItemConfig next = config.getItems().get("Next Page");
        if (FishingGuiItems.visible(config.getItems().get("Rarity Weights"), player)) {
            addRarityWeights(gui, config.getItems().get("Rarity Weights"), config.getItems().get("Rarity Weight Entry"), plugin);
        }
        GuiItemConfig entry = config.getItems().get("Entry");
        if (!FishingGuiItems.visible(entry, player)) {
            plugin.getLogger().warning("The Entry item is missing from gui/leaderboard.yml");
            gui.show(player);
            return;
        }
        int[] slots = IntStream.range(1, rows - 1)
                .boxed()
                .flatMap(y -> IntStream.range(1, 8).mapToObj(x -> x + y * 9))
                .filter(slot -> slot >= entry.getX() + entry.getY() * 9)
                .filter(slot -> config.getItems().entrySet().stream().noneMatch(configured ->
                        !configured.getKey().equals("Entry") && FishingGuiItems.visible(configured.getValue(), player)
                                && slot == configured.getValue().getX() + configured.getValue().getY() * 9))
                .mapToInt(Integer::intValue)
                .toArray();
        List<FishingPlayer> rankings = playerManager.getPlayers().stream()
                .sorted(Comparator.comparingInt((FishingPlayer value) -> value.getScore(rarityManager)).reversed()).toList();
        int pageSize = slots.length;
        if (pageSize == 0) {
            gui.show(player);
            return;
        }
        int page = Math.max(0, Math.min(requestedPage, Math.max(0, (rankings.size() - 1) / pageSize)));
        addNavigation(gui, previous, player, page, Math.max(0, (rankings.size() - 1) / pageSize));
        addNavigation(gui, next, player, page, Math.max(0, (rankings.size() - 1) / pageSize));
        for (int index = page * pageSize; index < Math.min(rankings.size(), (page + 1) * pageSize); index++) {
            FishingPlayer fishing = rankings.get(index);
            int place = index + 1;
            OfflinePlayer target = plugin.getServer().getOfflinePlayer(fishing.getUniqueId());
            String name = target.getName() == null ? fishing.getUniqueId().toString().substring(0, 8) : target.getName();
            ItemStack icon = FishingGuiItems.build(entry, Material.PLAYER_HEAD,
                    new MiniMessagePlaceholder("position", place),
                    new MiniMessagePlaceholder("username", name),
                    new MiniMessagePlaceholder("score", fishing.getScore(rarityManager)));
            if (icon.getItemMeta() instanceof SkullMeta skullMeta) {
                skullMeta.setOwningPlayer(target);
                icon.setItemMeta(skullMeta);
            }
            addCaughtRarityLore(icon, config.getItems().get("Rarity Catch Entry"), fishing, plugin);
            int slot = slots[index - page * pageSize];
            gui.addItem(icon, (event, holder, item) -> event.setCancelled(true), slot % 9, slot / 9);
        }
        gui.show(player);
    }

    private void addNavigation(Gui gui, GuiItemConfig itemSettings, Player player, int page, int lastPage) {
        if (!FishingGuiItems.visible(itemSettings, player)) {
            return;
        }
        gui.addItem(FishingGuiItems.build(itemSettings, Material.ARROW), (event, holder, item) -> {
            event.setCancelled(true);
            if (!FishingGuiItems.visible(itemSettings, player)) {
                return;
            }
            String action = FishingGuiItems.action(itemSettings, event);
            int target = "PREVIOUS_PAGE".equalsIgnoreCase(action) ? page - 1 : "NEXT_PAGE".equalsIgnoreCase(action) ? page + 1 : page;
            if (target >= 0 && target <= lastPage && target != page) {
                FoliaScheduler.runForEntity(plugin, player, () -> openOwned(player, target), () -> {
                });
            }
        }, itemSettings.getX(), itemSettings.getY());
    }

    private void addRarityWeights(Gui gui, GuiItemConfig itemSettings, GuiItemConfig lineSettings,
                                  UltimateFishing plugin) {
        if (itemSettings == null) {
            return;
        }
        ItemStack icon = FishingGuiItems.build(itemSettings, Material.BOOK);
        if (lineSettings != null) {
            List<Component> lore = itemLore(icon);
            for (var rarity : rarityManager.getRarities()) {
                lore.add(AdventureUtils.formatComponent(lineSettings.getName(),
                        new MiniMessagePlaceholder("rarity", rarity.rarity()),
                        new MiniMessagePlaceholder("weight", rarity.weight())));
            }
            setItemLore(icon, lore);
        }
        gui.addItem(icon, (event, holder, item) -> event.setCancelled(true), itemSettings.getX(), itemSettings.getY());
    }

    private void addCaughtRarityLore(ItemStack icon, GuiItemConfig lineSettings, FishingPlayer fishing,
                                     UltimateFishing plugin) {
        if (lineSettings == null || lineSettings.getName() == null) {
            return;
        }
        List<Component> lore = itemLore(icon);
        for (var rarity : rarityManager.getRarities()) {
            lore.add(AdventureUtils.formatComponent(lineSettings.getName(),
                    new MiniMessagePlaceholder("rarity", rarity.rarity()),
                    new MiniMessagePlaceholder("amount", fishing.getCaught(rarity))));
        }
        setItemLore(icon, lore);
    }
}

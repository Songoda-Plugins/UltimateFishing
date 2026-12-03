package com.songoda.ultimatefishing.commands;

import com.songoda.core.command.annotation.BaseCommand;
import com.songoda.core.command.annotation.Command;
import com.songoda.core.command.annotation.Current;
import com.songoda.core.command.annotation.Param;
import com.songoda.core.command.annotation.Permission;
import com.songoda.core.command.annotation.Sender;
import com.songoda.core.command.annotation.SubCommand;
import com.songoda.core.command.annotation.TabArgs;
import com.songoda.core.command.annotation.TabComplete;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.api.tournament.Tournament.TournamentState;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import com.songoda.ultimatefishing.config.TournamentConfig;
import com.songoda.ultimatefishing.gui.GUIBaitShop;
import com.songoda.ultimatefishing.gui.GUILeaderboard;
import com.songoda.ultimatefishing.gui.GUISell;
import com.songoda.ultimatefishing.gui.GUISettings;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Command(value = "uf", aliases = {"ultimatefishing"})
public final class UltimateFishingCommand {

    @Inject
    private EconomyUtil economyUtil;
    @Inject
    private RarityManager rarityManager;
    @Inject
    private BaitManager baitManager;
    @Inject
    private PlayerManager playerManager;
    @Inject
    private TournamentManager tournamentManager;
    @Inject
    private TournamentConfig tournamentConfig;
    @Inject
    private UltimateFishing plugin;
    @Inject
    private GUISell sellGui;
    @Inject
    private GUIBaitShop baitShopGui;
    @Inject
    private GUILeaderboard leaderboardGui;
    @Inject
    private GUISettings settingsGui;

    private void sendToSender(CommandSender sender, String key, MiniMessagePlaceholder... placeholders) {
        if (sender instanceof Player player) {
            FoliaScheduler.runForEntity(plugin, player, () -> Lang.send(player, key, placeholders), () -> {
            });
        } else {
            FoliaScheduler.runGlobal(plugin, () -> Lang.send(sender, key, placeholders));
        }
    }

    private static Long parseDuration(String duration) {
        if (duration == null || duration.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(duration);
        } catch (NumberFormatException ignored) {
        }
        char suffix = Character.toLowerCase(duration.charAt(duration.length() - 1));
        long multiplier = switch (suffix) {
            case 's' -> 1L;
            case 'm' -> 60L;
            case 'h' -> 3600L;
            case 'd' -> 86400L;
            default -> 0L;
        };
        if (multiplier == 0L) {
            return null;
        }
        try {
            return Math.multiplyExact(Long.parseLong(duration.substring(0, duration.length() - 1)), multiplier);
        } catch (NumberFormatException | ArithmeticException ignored) {
            return null;
        }
    }

    @BaseCommand
    public void help(@Sender CommandSender sender) {
        Lang.send(sender, "Commands.Help");
    }

    @SubCommand("sell")
    @Permission("ultimatefishing.sell")
    public void sell(@Sender Player player) {
        sellGui.open(player);
    }

    @SubCommand("sellall")
    @Permission("ultimatefishing.sellall")
    public void sellAll(@Sender Player player) {
        var inventory = player.getInventory();
        ItemStack[] storage = inventory.getStorageContents();
        Map<Integer, ItemStack> toSell = new LinkedHashMap<>();
        double total = 0;
        for (int slot = 0; slot < storage.length; slot++) {
            ItemStack item = storage[slot];
            var rarity = rarityManager.getRarity(item);
            if (rarity == null) {
                continue;
            }
            toSell.put(slot, item.clone());
            total += rarity.sellPrice() * item.getAmount();
        }
        if (total <= 0) {
            Lang.sendPrefixed(player, "Commands.Sell All Failed");
            return;
        }
        for (Integer slot : toSell.keySet()) {
            inventory.setItem(slot, null);
        }
        if (!economyUtil.deposit(player, total)) {
            for (Map.Entry<Integer, ItemStack> entry : toSell.entrySet()) {
                inventory.setItem(entry.getKey(), entry.getValue());
            }
            Lang.sendPrefixed(player, "Commands.Sell All Failed");
            return;
        }
        Lang.send(player, "Commands.Sell All Success", new MiniMessagePlaceholder("total", economyUtil.format(total)));
    }

    @SubCommand("baitshop")
    @Permission("ultimatefishing.baitshop")
    public void baitShop(@Sender Player player) {
        baitShopGui.open(player);
    }

    @SubCommand("leaderboard")
    @Permission("ultimatefishing.leaderboard")
    public void leaderboard(@Sender Player player) {
        leaderboardGui.open(player);
    }

    @SubCommand("give {player} {**}")
    @Permission("ultimatefishing.give")
    public void give(@Sender CommandSender sender, @Param("player") String playerName, @Param("**") BaitResolver.Selection selection) {
        if (selection == null || selection.bait() == null) {
            Lang.send(sender, "Commands.Invalid Bait", new MiniMessagePlaceholder("bait", selection == null ? "" : selection.input()));
            return;
        }
        Bait bait = selection.bait();
        String amountValue = selection.amount();
        int amount;
        try {
            amount = Integer.parseInt(amountValue);
        } catch (NumberFormatException exception) {
            Lang.send(sender, "Commands.Invalid Amount", new MiniMessagePlaceholder("amount", amountValue));
            return;
        }
        if (amount < 1) {
            Lang.send(sender, "Commands.Invalid Amount", new MiniMessagePlaceholder("amount", amountValue));
            return;
        }
        FoliaScheduler.runGlobal(plugin, () -> {
            Player player = Bukkit.getPlayer(playerName);
            if (player == null) {
                sendToSender(sender, "Commands.Invalid Player", new MiniMessagePlaceholder("player", playerName));
                return;
            }
            FoliaScheduler.runForEntity(plugin, player, () -> {
                player.getInventory().addItem(bait.asItemStack(amount)).values().forEach(leftover ->
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover));
                Lang.send(player, "Commands.Bait Given", new MiniMessagePlaceholder("amount", amount), new MiniMessagePlaceholder("bait", bait.getBait()));
                if (!(sender instanceof Player senderPlayer) || !senderPlayer.getUniqueId().equals(player.getUniqueId())) {
                    sendToSender(sender, "Commands.Bait Given Sender",
                            new MiniMessagePlaceholder("prefix", Lang.getComponent("General.Plugin Prefix")),
                            new MiniMessagePlaceholder("player", player.getName()),
                            new MiniMessagePlaceholder("amount", amount),
                            new MiniMessagePlaceholder("bait", bait.getBait()));
                }
            }, () -> sendToSender(sender, "Commands.Invalid Player",
                    new MiniMessagePlaceholder("player", playerName)));
        });
    }

    @SubCommand("reload")
    @Permission("ultimatefishing.admin")
    public void reload(@Sender CommandSender sender) {
        plugin.reload();
        Lang.sendPrefixed(sender, "Commands.Reloaded");
    }

    @SubCommand("resetplayer {player}")
    @Permission("ultimatefishing.resetplayer")
    public void reset(@Sender CommandSender sender, @Param("player") String playerName) {
        playerManager.resetPlayer(Bukkit.getOfflinePlayer(playerName));
        Lang.sendPrefixed(sender, "Commands.Reset");
    }

    @SubCommand("settings")
    @Permission("ultimatefishing.admin")
    public void settings(@Sender Player player) {
        settingsGui.open(player);
    }

    @SubCommand("tournament start {**}")
    @Permission("ultimatefishing.tournament.start")
    public void tournamentStart(@Sender CommandSender sender, @Param("**") String arguments) {
        if (!requireTournamentsEnabled(sender)) {
            return;
        }
        var manager = tournamentManager;
        String name = Lang.getString("Tournament.Manual Name");
        long duration = tournamentConfig.getDefaultDuration();
        if (duration <= 0) {
            duration = 300;
        }
        if (arguments != null && !arguments.isBlank()) {
            String[] parts = arguments.trim().split("\\s+");
            Long parsedDuration = parseDuration(parts[parts.length - 1]);
            if (parsedDuration != null) {
                if (parsedDuration <= 0 || parsedDuration > Long.MAX_VALUE / 1000 - System.currentTimeMillis() / 1000) {
                    Lang.send(sender, "Tournament.Invalid Duration");
                    return;
                }
                duration = parsedDuration;
                if (parts.length > 1) {
                    name = String.join(" ", java.util.Arrays.copyOf(parts, parts.length - 1));
                }
            } else {
                name = arguments.trim();
            }
        }
        if (!manager.hasActiveTournament() && manager.getOnlinePlayerNames().size() < tournamentConfig.getMinimumPlayers()) {
            Lang.send(sender, "Tournament.Not Enough Players",
                    new MiniMessagePlaceholder("minimum", tournamentConfig.getMinimumPlayers()));
            return;
        }
        if (!manager.createTournament(name, duration)) {
            Lang.sendPrefixed(sender, "Tournament.Cannot Start");
            return;
        }
        if (manager.startTournament(tournamentConfig.getCountdownDuration())) {
            Lang.sendPrefixed(sender, "Tournament.Started");
            return;
        }
        manager.stopTournament();
        Lang.sendPrefixed(sender, "Tournament.Cannot Start");
    }

    @SubCommand("tournament stop")
    @Permission("ultimatefishing.tournament.stop")
    public void tournamentStop(@Sender CommandSender sender) {
        if (!requireTournamentsEnabled(sender)) {
            return;
        }
        Lang.sendPrefixed(sender, tournamentManager.stopTournament() ? "Tournament.Stopped" : "Tournament.Not Active");
    }

    @SubCommand("tournament")
    @Permission("ultimatefishing.tournament")
    public void tournamentInfo(@Sender CommandSender sender) {
        if (!requireTournamentsEnabled(sender)) {
            return;
        }
        var tournament = tournamentManager.getActiveTournament();
        if (tournament == null || tournament.getState() == TournamentState.ENDED) {
            Lang.send(sender, "Tournament.Status Empty");
            Lang.send(sender, "Tournament.Help Header");
            Lang.send(sender, "Tournament.Help Start");
            Lang.send(sender, "Tournament.Help Start Description");
            Lang.send(sender, "Tournament.Help Stop");
            Lang.send(sender, "Tournament.Help Top");
            return;
        }
        long remaining = tournament.getRemainingTime();
        Lang.send(sender, "Tournament.Status",
                new MiniMessagePlaceholder("name", tournament.getName()),
                new MiniMessagePlaceholder("state", tournament.getState().name()),
                new MiniMessagePlaceholder("participants", tournament.getParticipantCount()),
                new MiniMessagePlaceholder("minutes", remaining / 60000),
                new MiniMessagePlaceholder("seconds", (remaining % 60000) / 1000));
        if (sender instanceof Player player) {
            var participant = tournament.getParticipant(player.getUniqueId());
            if (participant != null) {
                Lang.send(sender, "Tournament.Status Participant",
                        new MiniMessagePlaceholder("points", participant.getPoints()),
                        new MiniMessagePlaceholder("catches", participant.getTotalCatches()));
            }
        }
    }

    @SubCommand("tournament top")
    @Permission("ultimatefishing.tournament")
    public void tournamentTop(@Sender CommandSender sender) {
        if (!requireTournamentsEnabled(sender)) {
            return;
        }
        showTournamentTop(sender);
    }

    @SubCommand("tournament leaderboard")
    @Permission("ultimatefishing.tournament")
    public void tournamentLeaderboard(@Sender CommandSender sender) {
        if (!requireTournamentsEnabled(sender)) {
            return;
        }
        showTournamentTop(sender);
    }

    @TabComplete
    public List<String> completeRoot(@Sender CommandSender sender, @Current String current) {
        List<String> options = new ArrayList<>();
        if (sender instanceof Player) {
            addIfPermitted(options, sender, "sell", "ultimatefishing.sell");
            addIfPermitted(options, sender, "sellall", "ultimatefishing.sellall");
            addIfPermitted(options, sender, "baitshop", "ultimatefishing.baitshop");
            addIfPermitted(options, sender, "leaderboard", "ultimatefishing.leaderboard");
            addIfPermitted(options, sender, "settings", "ultimatefishing.admin");
        }
        addIfPermitted(options, sender, "give", "ultimatefishing.give");
        addIfPermitted(options, sender, "reload", "ultimatefishing.admin");
        addIfPermitted(options, sender, "resetplayer", "ultimatefishing.resetplayer");
        if (tournamentConfig.isEnabled() && (sender.hasPermission("ultimatefishing.tournament")
                || sender.hasPermission("ultimatefishing.tournament.start") || sender.hasPermission("ultimatefishing.tournament.stop"))) {
            options.add("tournament");
        }
        return prefixed(options, current);
    }

    @TabComplete(command = "give {player} {bait} {amount}")
    @Permission("ultimatefishing.give")
    public List<String> completeGive(@TabArgs String[] args, @Current String current) {
        if (args.length == 2) return prefixed(tournamentManager.getOnlinePlayerNames(), current);
        if (args.length < 3) return List.of();
        String previous = String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1));
        List<String> options = new ArrayList<>();
        String prefix = previous.isEmpty() ? "" : previous + " ";
        for (Bait bait : baitManager.getBaits()) {
            String name = bait.getBait();
            if (previous.isEmpty()) {
                String alias = BaitResolver.token(name);
                if (BaitResolver.find(baitManager, alias) == bait) {
                    options.add(alias);
                }
            }
            if (name.regionMatches(true, 0, prefix, 0, prefix.length())) {
                options.add(name.substring(prefix.length()).split(" ", 2)[0]);
            }
        }
        if (!previous.isEmpty() && BaitResolver.find(baitManager, previous) != null) {
            options.addAll(List.of("1", "2", "3"));
        }
        return prefixed(options.stream().distinct().toList(), current);
    }

    @TabComplete(command = "resetplayer {player}", argIndex = 1)
    @Permission("ultimatefishing.resetplayer")
    public List<String> completeResetPlayer(@TabArgs String[] args, @Current String current) {
        return args.length == 2 ? prefixed(tournamentManager.getOnlinePlayerNames(), current) : List.of();
    }

    @TabComplete(command = "tournament {subcommand}", argIndex = 1)
    public List<String> completeTournament(@Sender CommandSender sender, @TabArgs String[] args, @Current String current) {
        if (args.length != 2 || !tournamentConfig.isEnabled()) {
            return List.of();
        }
        List<String> options = new ArrayList<>();
        addIfPermitted(options, sender, "start", "ultimatefishing.tournament.start");
        addIfPermitted(options, sender, "stop", "ultimatefishing.tournament.stop");
        addIfPermitted(options, sender, "top", "ultimatefishing.tournament");
        addIfPermitted(options, sender, "leaderboard", "ultimatefishing.tournament");
        return prefixed(options, current);
    }

    @TabComplete(command = "tournament start {**}")
    @Permission("ultimatefishing.tournament.start")
    public List<String> completeTournamentDurations(@TabArgs String[] args, @Current String current) {
        if (args.length < 3 || !tournamentConfig.isEnabled()) {
            return List.of();
        }
        return prefixed(List.of("60", "300", "600", "30m", "1h"), current);
    }

    private static void addIfPermitted(List<String> options, CommandSender sender, String option, String permission) {
        if (sender.hasPermission(permission)) {
            options.add(option);
        }
    }

    private static List<String> prefixed(List<String> values, String current) {
        String prefix = current == null ? "" : current.toLowerCase(Locale.ROOT);
        return values.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    private void showTournamentTop(CommandSender sender) {
        var tournament = tournamentManager.getActiveTournament();
        if (tournament == null || tournament.getState() == TournamentState.WAITING) {
            Lang.send(sender, "Tournament.Top Empty");
            return;
        }
        Lang.send(sender, "Tournament.Top Header");
        var participants = tournament.getTopParticipants(10);
        if (participants.isEmpty()) {
            Lang.send(sender, "Tournament.Top No Participants");
            return;
        }
        var manager = tournamentManager;
        for (int index = 0; index < participants.size(); index++) {
            var participant = participants.get(index);
            String playerName = manager.getOnlinePlayerName(participant.getPlayerUUID());
            Lang.send(sender, "Tournament.Top Entry",
                    new MiniMessagePlaceholder("position", index + 1),
                    new MiniMessagePlaceholder("username", playerName == null ? Lang.getString("Tournament.Unknown Player") : playerName),
                    new MiniMessagePlaceholder("points", participant.getPoints()),
                    new MiniMessagePlaceholder("catches", participant.getTotalCatches()));
        }
    }

    private boolean requireTournamentsEnabled(CommandSender sender) {
        if (tournamentConfig.isEnabled()) {
            return true;
        }
        Lang.send(sender, "Tournament.Disabled");
        return false;
    }

}

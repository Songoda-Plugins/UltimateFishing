package com.songoda.ultimatefishing.commands;

import com.songoda.ultimatefishing.config.TournamentConfig;
import com.songoda.ultimatefishing.tournament.TournamentManager;
import com.songoda.ultimatefishing.player.PlayerManager;
import com.songoda.ultimatefishing.bait.BaitManager;
import com.songoda.ultimatefishing.rarity.RarityManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.gui.GUIBaitShop;
import com.songoda.ultimatefishing.gui.GUILeaderboard;
import com.songoda.ultimatefishing.gui.GUISettings;
import com.songoda.ultimatefishing.gui.GUISell;
import com.songoda.ultimatefishing.bait.Bait;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.core.vortexcore.command.annotation.BaseCommand;
import com.songoda.core.vortexcore.command.annotation.Command;
import com.songoda.core.vortexcore.command.annotation.Current;
import com.songoda.core.vortexcore.command.annotation.Param;
import com.songoda.core.vortexcore.command.annotation.Permission;
import com.songoda.core.vortexcore.command.annotation.Sender;
import com.songoda.core.vortexcore.command.annotation.SubCommand;
import com.songoda.core.vortexcore.command.annotation.TabComplete;
import com.songoda.core.vortexcore.text.MiniMessagePlaceholder;
import com.songoda.core.vortexcore.text.lang.Lang;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import com.songoda.ultimatefishing.tournament.Tournament.TournamentState;

import java.util.List;
import java.util.Locale;

@Command(value = "uf", aliases = {"ultimatefishing"})
public final class UltimateFishingCommand {
    @Inject private EconomyUtil economyUtil;
    @Inject private RarityManager rarityManager;
    @Inject private BaitManager baitManager;
    @Inject private PlayerManager playerManager;
    @Inject private TournamentManager tournamentManager;
    @Inject private TournamentConfig tournamentConfig;
    @Inject private UltimateFishing plugin;
    @Inject private GUISell sellGui;
    @Inject private GUIBaitShop baitShopGui;
    @Inject private GUILeaderboard leaderboardGui;
    @Inject private GUISettings settingsGui;
    @BaseCommand
    public void help(@Sender CommandSender sender) { Lang.send(sender, "Commands.Help"); }

    @SubCommand("sell") @Permission("ultimatefishing.sell")
    public void sell(@Sender Player player) { sellGui.open(player); }

    @SubCommand("sellall") @Permission("ultimatefishing.sellall")
    public void sellAll(@Sender Player player) {
        var inventory = player.getInventory();
        double total = rarityManager.calculateTotalValue(inventory);
        if (total <= 0 || !economyUtil.deposit(player, total)) {
            Lang.sendPrefixed(player, "Commands.Sell All Failed");
            return;
        }
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (rarityManager.getRarity(item) != null) {
                inventory.setItem(slot, null);
            }
        }
        Lang.send(player, "Commands.Sell All Success", new MiniMessagePlaceholder("total", economyUtil.format(total)));
    }

    @SubCommand("baitshop") @Permission("ultimatefishing.baitshop")
    public void baitShop(@Sender Player player) { baitShopGui.open(player); }

    @SubCommand("leaderboard") @Permission("ultimatefishing.leaderboard")
    public void leaderboard(@Sender Player player) { leaderboardGui.open(player); }

    @SubCommand("give {player} {bait} {amount=1}") @Permission("ultimatefishing.give")
    public void give(@Sender CommandSender sender, @Param("player") String playerName, @Param("bait") String baitName,
                     @Param("amount") String amountValue) {
        Bait bait = baitManager.getBait(baitName.replace('_', ' '));
        if (bait == null) {
            sendToSender(sender, () -> Lang.send(sender, "Commands.Invalid Bait", new MiniMessagePlaceholder("bait", baitName)));
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(amountValue);
        } catch (NumberFormatException exception) {
            sendToSender(sender, () -> Lang.send(sender, "Commands.Invalid Amount", new MiniMessagePlaceholder("amount", amountValue)));
            return;
        }
        if (amount < 1) {
            sendToSender(sender, () -> Lang.send(sender, "Commands.Invalid Amount", new MiniMessagePlaceholder("amount", amountValue)));
            return;
        }
        FoliaScheduler.runGlobal(plugin, () -> {
            Player player = Bukkit.getPlayer(playerName);
            if (player == null) {
                sendToSender(sender, () -> Lang.send(sender, "Commands.Invalid Player", new MiniMessagePlaceholder("player", playerName)));
                return;
            }
            FoliaScheduler.runForEntity(plugin, player, () -> {
                player.getInventory().addItem(bait.asItemStack(amount)).values().forEach(leftover ->
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover));
                Lang.send(player, "Commands.Bait Given", new MiniMessagePlaceholder("amount", amount), new MiniMessagePlaceholder("bait", bait.getBait()));
                if (!(sender instanceof Player senderPlayer) || !senderPlayer.getUniqueId().equals(player.getUniqueId())) {
                    sendToSender(sender, () -> Lang.send(sender, "Commands.Bait Given Sender",
                            new MiniMessagePlaceholder("prefix", Lang.getComponent("General.Plugin Prefix")),
                            new MiniMessagePlaceholder("player", player.getName()),
                            new MiniMessagePlaceholder("amount", amount),
                            new MiniMessagePlaceholder("bait", bait.getBait())));
                }
            }, () -> sendToSender(sender, () -> Lang.send(sender, "Commands.Invalid Player",
                    new MiniMessagePlaceholder("player", playerName))));
        });
    }

    @SubCommand("reload") @Permission("ultimatefishing.admin")
    public void reload(@Sender CommandSender sender) { plugin.reload(); Lang.sendPrefixed(sender, "Commands.Reloaded"); }

    @SubCommand("resetplayer {player}") @Permission("ultimatefishing.admin")
    public void reset(@Sender CommandSender sender, @Param("player") String playerName) {
        playerManager.resetPlayer(Bukkit.getOfflinePlayer(playerName));
        Lang.sendPrefixed(sender, "Commands.Reset");
    }

    @SubCommand("settings") @Permission("ultimatefishing.admin")
    public void settings(@Sender Player player) { settingsGui.open(player); }

    @SubCommand("tournament start {**}") @Permission("ultimatefishing.tournament.start")
    public void tournamentStart(@Sender CommandSender sender, @Param("**") String arguments) {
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
        if (manager.createTournament(name, duration) && manager.startTournament(tournamentConfig.getCountdownDuration())) {
            Lang.sendPrefixed(sender, "Tournament.Started");
        } else {
            Lang.sendPrefixed(sender, "Tournament.Cannot Start");
        }
    }

    @SubCommand("tournament stop") @Permission("ultimatefishing.tournament.stop")
    public void tournamentStop(@Sender CommandSender sender) { Lang.sendPrefixed(sender, tournamentManager.stopTournament() ? "Tournament.Stopped" : "Tournament.Not Active"); }

    @SubCommand("tournament") @Permission("ultimatefishing.tournament")
    public void tournamentInfo(@Sender CommandSender sender) {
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

    @SubCommand("tournament top") @Permission("ultimatefishing.tournament")
    public void tournamentTop(@Sender CommandSender sender) {
        showTournamentTop(sender);
    }

    @SubCommand("tournament leaderboard") @Permission("ultimatefishing.tournament")
    public void tournamentLeaderboard(@Sender CommandSender sender) {
        showTournamentTop(sender);
    }

    @TabComplete(param = "bait")
    public List<String> completeBaits(@Current String current) {
        String prefix = current == null ? "" : current.toLowerCase(Locale.ROOT);
        return baitManager.getBaits().stream()
                .map(Bait::getBait)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .toList();
    }

    @TabComplete(param = "player")
    public List<String> completePlayers(@Current String current) {
        String prefix = current == null ? "" : current.toLowerCase(Locale.ROOT);
        return tournamentManager.getOnlinePlayerNames().stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .toList();
    }

    @TabComplete(param = "amount")
    public List<String> completeBaitAmounts(@Current String current) {
        String prefix = current == null ? "" : current.toLowerCase(Locale.ROOT);
        return List.of("1", "2", "3").stream().filter(value -> value.startsWith(prefix)).toList();
    }

    @TabComplete(param = "**")
    public List<String> completeTournamentDurations(@Current String current) {
        String prefix = current == null ? "" : current.toLowerCase(Locale.ROOT);
        return List.of("60", "300", "600", "30m", "1h").stream()
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(prefix))
                .toList();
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

    private void sendToSender(CommandSender sender, Runnable action) {
        if (sender instanceof Player player) {
            FoliaScheduler.runForEntity(plugin, player, action, () -> { });
        } else {
            FoliaScheduler.runGlobal(plugin, action);
        }
    }
}

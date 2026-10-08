package com.songoda.ultimatefishing.tournament;

import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.config.TournamentConfig;
import com.songoda.ultimatefishing.rarity.Rarity;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.core.vortexcore.text.lang.Lang;
import com.songoda.core.vortexcore.text.MiniMessagePlaceholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import net.kyori.adventure.text.Component;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class TournamentImpl implements Tournament {
    private final UltimateFishing plugin;
    private final EconomyUtil economyUtil;
    private final TournamentConfig config;
    private final Consumer<Tournament> onFinished;
    private final String name;
    private final long duration;
    private final Map<UUID, TournamentParticipant> participants = new ConcurrentHashMap<>();
    private volatile TournamentState state = TournamentState.WAITING;
    private volatile long endTime;
    private volatile ScheduledTask task;

    public TournamentImpl(String name, long duration, UltimateFishing plugin, TournamentConfig config, Consumer<Tournament> onFinished, EconomyUtil economyUtil) {
        this.economyUtil = economyUtil;
        this.name = name;
        this.duration = duration;
        this.plugin = plugin;
        this.config = config;
        this.onFinished = onFinished;
    }
    public synchronized void startCountdown(int seconds) {
        if (state != TournamentState.WAITING) {
            return;
        }
        state = TournamentState.COUNTDOWN;
        FoliaScheduler.runGlobal(plugin, () -> {
            scheduleCountdown(seconds);
        });
    }

    private synchronized void scheduleCountdown(int seconds) {
        if (state != TournamentState.COUNTDOWN) {
            return;
        }
        int[] remaining = {seconds};
        task = FoliaScheduler.runGlobalTimer(plugin, scheduledTask -> {
            if (state != TournamentState.COUNTDOWN) {
                scheduledTask.cancel();
                return;
            }
            if (remaining[0] <= 0) {
                scheduledTask.cancel();
                start();
                return;
            }
            Component announcement = countdownAnnouncement(remaining[0]);
            if (announcement != null) {
                Bukkit.broadcast(Lang.getComponent("Tournament.Countdown Announcement",
                        new MiniMessagePlaceholder("name", name), new MiniMessagePlaceholder("time", announcement)));
            }
            remaining[0]--;
        }, 0L, 20L);
    }
    private synchronized void start() {
        if (state != TournamentState.COUNTDOWN) {
            return;
        }
        cancelTask();
        state = TournamentState.ACTIVE;
        endTime = System.currentTimeMillis() + duration * 1000L;
        Bukkit.broadcast(Lang.getComponent("Tournament.Start Announcement", new MiniMessagePlaceholder("name", name)));
        Bukkit.broadcast(Lang.getComponent("Tournament.Duration Announcement",
                new MiniMessagePlaceholder("duration", duration / 60)));
        task = FoliaScheduler.runGlobalTimer(plugin, scheduledTask -> {
            if (getRemainingTime() <= 0) {
                scheduledTask.cancel();
                finishOnGlobal();
            }
        }, 20L, 20L);
    }
    public void end() {
        FoliaScheduler.runGlobal(plugin, this::finishOnGlobal);
    }
    private void finishOnGlobal() {
        List<TournamentParticipant> top;
        synchronized (this) {
            if (state == TournamentState.ENDED) {
                return;
            }
            cancelTask();
            state = TournamentState.ENDED;
            top = getTopParticipants(3);
        }
        try {
            Bukkit.broadcast(Lang.getComponent("Tournament.Ending Announcement"));
            if (top.isEmpty()) {
                Bukkit.broadcast(Lang.getComponent("Tournament.No Participants"));
                return;
            }
            Bukkit.broadcast(Lang.getComponent("Tournament.Winners Header"));
            for (int i = 0; i < top.size(); i++) {
                TournamentParticipant winner = top.get(i);
                Player player = Bukkit.getPlayer(winner.getPlayerUUID());
                String username = winner.getPlayerName() == null
                        ? Lang.getString("Tournament.Unknown Player") : winner.getPlayerName();
                Bukkit.broadcast(Lang.getComponent("Tournament.Winner",
                        new MiniMessagePlaceholder("place", placeName(i + 1)),
                        new MiniMessagePlaceholder("username", username),
                        new MiniMessagePlaceholder("points", winner.getPoints())));
                if (player != null) {
                    int place = i;
                    FoliaScheduler.runForEntity(plugin, player, () -> distributeReward(player, place), () -> { });
                }
            }
        } finally {
            onFinished.accept(this);
        }
    }
    public synchronized void recordCatch(Player player, Rarity rarity) {
        if (state != TournamentState.ACTIVE) {
            return;
        }
        TournamentParticipant participant = participants.computeIfAbsent(player.getUniqueId(),
                uuid -> new TournamentParticipant(uuid, player.getName()));
        participant.setPlayerName(player.getName());
        participant.addCatch(rarity, rarity.getTournamentValue());
        if (participant.getTotalCatches() == 1) {
            Lang.send(player, "Tournament.Auto Entry");
        }
        Lang.send(player, "Tournament.Catch",
                new MiniMessagePlaceholder("rarity", rarity.getRarity()),
                new MiniMessagePlaceholder("points", rarity.getTournamentValue()),
                new MiniMessagePlaceholder("total", participant.getPoints()));
    }
    public synchronized List<TournamentParticipant> getTopParticipants(int count) { return participants.values().stream().map(TournamentParticipant::snapshot).sorted(Comparator.comparingInt(TournamentParticipant::getPoints).reversed()).limit(Math.max(0, count)).toList(); }
    public synchronized List<TournamentParticipant> getAllParticipants() { return participants.values().stream().map(TournamentParticipant::snapshot).toList(); }
    public boolean isParticipant(UUID uuid) { return participants.containsKey(uuid); }
    public TournamentParticipant getParticipant(UUID uuid) { return participants.get(uuid); }
    public String getName() { return name; }
    public TournamentState getState() { return state; }
    public long getRemainingTime() { return state == TournamentState.ACTIVE ? Math.max(0, endTime - System.currentTimeMillis()) : 0; }
    public long getDuration() { return duration; }
    public int getParticipantCount() { return participants.size(); }
    public synchronized void shutdown() {
        state = TournamentState.ENDED;
        cancelTask();
    }
    private void cancelTask() {
        if (task != null) {
            task.cancel();
        }
        task = null;
    }

    private void distributeReward(Player player, int place) {
        if (!config.isRewardsEnabled()) {
            return;
        }

        String rewardType = switch (place) {
            case 0 -> config.getFirstPlaceRewardType();
            case 1 -> config.getSecondPlaceRewardType();
            default -> config.getThirdPlaceRewardType();
        };
        double economyAmount = switch (place) {
            case 0 -> config.getFirstPlaceReward();
            case 1 -> config.getSecondPlaceReward();
            default -> config.getThirdPlaceReward();
        };
        List<String> items = switch (place) {
            case 0 -> config.getFirstPlaceItems();
            case 1 -> config.getSecondPlaceItems();
            default -> config.getThirdPlaceItems();
        };
        if (rewardType == null) {
            return;
        }

        String placeName = placeName(place + 1);
        if ((rewardType.equalsIgnoreCase("ECONOMY") || rewardType.equalsIgnoreCase("BOTH")) && economyAmount > 0) {
            if (economyUtil.deposit(player, economyAmount)) {
                Lang.send(player, "Tournament.Economy Reward",
                    new MiniMessagePlaceholder("reward", economyUtil.format(economyAmount)),
                    new MiniMessagePlaceholder("place", placeName));
            } else {
                Lang.send(player, "Tournament.Economy Reward Failed");
                plugin.getLogger().warning("Could not pay tournament reward to " + player.getUniqueId());
            }
        }
        if ((rewardType.equalsIgnoreCase("ITEM") || rewardType.equalsIgnoreCase("BOTH")) && items != null && !items.isEmpty()) {
            for (String configuredItem : items) {
                String[] parts = configuredItem.split(":", 2);
                if (parts.length != 2) {
                    plugin.getLogger().warning("Invalid tournament reward item: " + configuredItem);
                    continue;
                }
                try {
                    Material material = Material.valueOf(parts[0].trim().toUpperCase(java.util.Locale.ROOT));
                    int amount = Integer.parseInt(parts[1].trim());
                    if (material.isAir() || amount <= 0) {
                        throw new IllegalArgumentException("Material and amount must be usable");
                    }
                    ItemStack reward = new ItemStack(material, amount);
                    player.getInventory().addItem(reward).values().forEach(leftover ->
                            player.getWorld().dropItemNaturally(player.getLocation(), leftover));
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning("Invalid tournament reward item '" + configuredItem + "': " + exception.getMessage());
                }
            }
            Lang.send(player, "Tournament.Item Reward", new MiniMessagePlaceholder("place", placeName));
        }
    }

    private static Component countdownAnnouncement(int seconds) {
        return switch (seconds) {
            case 600 -> Lang.getComponent("Tournament.Countdown Ten Minutes");
            case 300 -> Lang.getComponent("Tournament.Countdown Five Minutes");
            case 60 -> Lang.getComponent("Tournament.Countdown One Minute");
            case 30 -> Lang.getComponent("Tournament.Countdown Thirty Seconds");
            case 10 -> Lang.getComponent("Tournament.Countdown Ten Seconds");
            case 3, 2, 1 -> Lang.getComponent("Tournament.Countdown Seconds", new MiniMessagePlaceholder("seconds", seconds));
            default -> null;
        };
    }

    private static String placeName(int place) {
        return switch (place) {
            case 1 -> Lang.getString("Tournament.Place First");
            case 2 -> Lang.getString("Tournament.Place Second");
            default -> Lang.getString("Tournament.Place Third");
        };
    }

}

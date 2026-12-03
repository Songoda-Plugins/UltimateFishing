package com.songoda.ultimatefishing.tournament;

import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.tournament.Tournament;
import com.songoda.ultimatefishing.api.tournament.TournamentParticipant;
import com.songoda.ultimatefishing.config.TournamentConfig;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.core.compatibility.folia.SchedulerTask;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class TournamentImpl implements Tournament {
    private final UltimateFishing plugin;
    private final EconomyUtil economyUtil;
    private final TournamentConfig config;
    private final Consumer<Tournament> onFinished;
    private final BiConsumer<UUID, List<ItemStack>> queueItemRewards;
    private final String name;
    private final long duration;
    private final Map<UUID, TournamentParticipant> participants = new ConcurrentHashMap<>();
    private volatile TournamentState state = TournamentState.WAITING;
    private volatile long endTime;
    private volatile SchedulerTask task;

    public TournamentImpl(String name, long duration, UltimateFishing plugin, TournamentConfig config,
                          Consumer<Tournament> onFinished, BiConsumer<UUID, List<ItemStack>> queueItemRewards,
                          EconomyUtil economyUtil) {
        this.economyUtil = economyUtil;
        this.name = name;
        this.duration = duration;
        this.plugin = plugin;
        this.config = config;
        this.onFinished = onFinished;
        this.queueItemRewards = queueItemRewards;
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
        task = FoliaScheduler.runGlobalTimer(plugin, () -> {
            if (state != TournamentState.COUNTDOWN) {
                return;
            }
            if (remaining[0] <= 0) {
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
        task = FoliaScheduler.runGlobalTimer(plugin, () -> {
            if (getRemainingTime() <= 0) {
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
                OfflinePlayer offlineWinner = Bukkit.getOfflinePlayer(winner.getPlayerUUID());
                String username = winner.getPlayerName() == null
                        ? Lang.getString("Tournament.Unknown Player") : winner.getPlayerName();
                Bukkit.broadcast(Lang.getComponent("Tournament.Winner",
                        new MiniMessagePlaceholder("place", placeName(i + 1)),
                        new MiniMessagePlaceholder("username", username),
                        new MiniMessagePlaceholder("points", winner.getPoints())));
                int place = i;
                Player online = offlineWinner.getPlayer();
                if (online != null) {
                    FoliaScheduler.runForEntity(plugin, online,
                            () -> distributeReward(offlineWinner, place, online),
                            () -> FoliaScheduler.runGlobal(plugin,
                                    () -> distributeReward(offlineWinner, place, null)));
                } else {
                    distributeReward(offlineWinner, place, null);
                }
            }
        } finally {
            onFinished.accept(this);
        }
    }

    public synchronized void recordCatch(@NotNull Player player, @NotNull Rarity rarity) {
        if (state != TournamentState.ACTIVE) {
            return;
        }
        TournamentParticipant participant = participants.computeIfAbsent(player.getUniqueId(),
                uuid -> new TournamentParticipant(uuid, player.getName()));
        participant.setPlayerName(player.getName());
        participant.addCatch(rarity, rarity.tournamentValue());
        if (participant.getTotalCatches() == 1) {
            Lang.send(player, "Tournament.Auto Entry");
        }
        Lang.send(player, "Tournament.Catch",
                new MiniMessagePlaceholder("rarity", rarity.rarity()),
                new MiniMessagePlaceholder("points", rarity.tournamentValue()),
                new MiniMessagePlaceholder("total", participant.getPoints()));
    }

    public synchronized @NotNull List<TournamentParticipant> getTopParticipants(int count) {
        return participants.values().stream().map(TournamentParticipant::snapshot).sorted(Comparator.comparingInt(TournamentParticipant::getPoints).reversed()).limit(Math.max(0, count)).toList();
    }

    public synchronized @NotNull List<TournamentParticipant> getAllParticipants() {
        return participants.values().stream().map(TournamentParticipant::snapshot).toList();
    }

    public boolean isParticipant(@NotNull UUID uuid) {
        return participants.containsKey(uuid);
    }

    public TournamentParticipant getParticipant(@NotNull UUID uuid) {
        TournamentParticipant participant = participants.get(uuid);
        return participant == null ? null : participant.snapshot();
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull TournamentState getState() {
        return state;
    }

    public long getRemainingTime() {
        return state == TournamentState.ACTIVE ? Math.max(0, endTime - System.currentTimeMillis()) : 0;
    }

    public long getDuration() {
        return duration;
    }

    public int getParticipantCount() {
        return participants.size();
    }

    public synchronized void shutdown() {
        state = TournamentState.ENDED;
        cancelTask();
    }

    private void cancelTask() {
        if (task != null) {
            FoliaScheduler.cancel(task);
        }
        task = null;
    }

    private void distributeReward(OfflinePlayer winner, int place, Player online) {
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
            if (economyUtil.deposit(winner, economyAmount)) {
                if (online != null) {
                    Lang.send(online, "Tournament.Economy Reward",
                            new MiniMessagePlaceholder("reward", economyUtil.format(economyAmount)),
                            new MiniMessagePlaceholder("place", placeName));
                }
            } else {
                if (online != null) {
                    Lang.send(online, "Tournament.Economy Reward Failed");
                }
                plugin.getLogger().warning("Could not pay tournament reward to " + winner.getUniqueId());
            }
        }
        if ((rewardType.equalsIgnoreCase("ITEM") || rewardType.equalsIgnoreCase("BOTH")) && items != null && !items.isEmpty()) {
            List<ItemStack> rewards = parseItemRewards(items);
            if (rewards.isEmpty()) {
                return;
            }
            if (online != null) {
                for (ItemStack reward : rewards) {
                    online.getInventory().addItem(reward).values().forEach(leftover ->
                            online.getWorld().dropItemNaturally(online.getLocation(), leftover));
                }
                Lang.send(online, "Tournament.Item Reward", new MiniMessagePlaceholder("place", placeName));
            } else {
                queueItemRewards.accept(winner.getUniqueId(), rewards);
            }
        }
    }

    private List<ItemStack> parseItemRewards(List<String> items) {
        List<ItemStack> rewards = new ArrayList<>();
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
                rewards.add(new ItemStack(material, amount));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid tournament reward item '" + configuredItem + "': " + exception.getMessage());
            }
        }
        return rewards;
    }

}

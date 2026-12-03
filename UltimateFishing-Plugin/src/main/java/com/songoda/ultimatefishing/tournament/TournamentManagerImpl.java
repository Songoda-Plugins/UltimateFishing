package com.songoda.ultimatefishing.tournament;

import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.tournament.Tournament;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import com.songoda.ultimatefishing.config.TournamentConfig;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.core.compatibility.folia.SchedulerTask;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;


@Component
public final class TournamentManagerImpl implements TournamentManager {
    private final Map<UUID, String> onlinePlayers = new ConcurrentHashMap<>();
    private final Map<UUID, List<ItemStack>> pendingItemRewards = new ConcurrentHashMap<>();
    @Inject
    private EconomyUtil economyUtil;
    @Inject
    private TournamentConfig tournamentConfig;
    @Inject
    private UltimateFishing plugin;
    private volatile Tournament activeTournament;
    private volatile SchedulerTask autoStartTask;
    private volatile boolean shuttingDown;

    public void initializeOnlineCount() {
        onlinePlayers.clear();
        Bukkit.getOnlinePlayers().forEach(player -> FoliaScheduler.runForEntity(plugin, player,
                () -> playerJoined(player), () -> {
                }));
    }

    public void playerJoined(@NotNull Player player) {
        onlinePlayers.put(player.getUniqueId(), player.getName());
        deliverPendingItemRewards(player);
    }

    public void playerLeft(@NotNull Player player) {
        onlinePlayers.remove(player.getUniqueId());
    }

    public @NotNull List<String> getOnlinePlayerNames() {
        return List.copyOf(onlinePlayers.values());
    }

    public String getOnlinePlayerName(@NotNull UUID playerId) {
        return onlinePlayers.get(playerId);
    }

    public synchronized boolean createTournament(@NotNull String name, long duration) {
        if (shuttingDown || (activeTournament != null && activeTournament.getState() != Tournament.TournamentState.ENDED)) {
            return false;
        }
        activeTournament = new TournamentImpl(name, Math.max(1, duration), plugin, tournamentConfig,
                this::tournamentFinished, this::queueItemRewards, economyUtil);
        return true;
    }

    public synchronized boolean startTournament(int countdownSeconds) {
        var config = tournamentConfig;
        if (activeTournament == null || !config.isEnabled() || activeTournament.getState() != Tournament.TournamentState.WAITING || onlinePlayers.size() < config.getMinimumPlayers())
            return false;
        activeTournament.startCountdown(Math.max(0, countdownSeconds));
        return true;
    }

    public synchronized boolean stopTournament() {
        if (activeTournament == null || activeTournament.getState() == Tournament.TournamentState.ENDED) return false;
        activeTournament.end();
        return true;
    }

    public void recordCatch(@NotNull Player player, @NotNull Rarity rarity) {
        Tournament tournament = activeTournament;
        if (tournament != null) {
            tournament.recordCatch(player, rarity);
        }
    }

    public boolean hasActiveTournament() {
        return activeTournament != null && activeTournament.getState() != Tournament.TournamentState.ENDED;
    }

    public boolean isInTournament(@NotNull Player player) {
        return activeTournament != null && activeTournament.isParticipant(player.getUniqueId());
    }

    public Tournament getActiveTournament() {
        return activeTournament;
    }

    public void startAutoTournamentSchedule() {
        if (tournamentConfig.isAutoStart()) {
            scheduleNextAutoTournament();
        }
    }

    public synchronized void shutdown() {
        shuttingDown = true;
        if (autoStartTask != null) {
            FoliaScheduler.cancel(autoStartTask);
            autoStartTask = null;
        }
        if (activeTournament != null) {
            activeTournament.shutdown();
        }
    }

    private synchronized void scheduleNextAutoTournament() {
        if (autoStartTask != null) {
            FoliaScheduler.cancel(autoStartTask);
            autoStartTask = null;
        }

        var config = tournamentConfig;
        if (shuttingDown || !config.isAutoStart()) {
            return;
        }

        long minimumMinutes = Math.max(1, config.getMinInterval());
        long maximumMinutes = Math.max(minimumMinutes, config.getMaxInterval());
        long delay = ThreadLocalRandom.current().nextLong(minimumMinutes * 1200L, maximumMinutes * 1200L + 1L);
        autoStartTask = FoliaScheduler.runGlobalLater(plugin, () -> {
            autoStartTask = null;
            if (config.isEnabled() && onlinePlayers.size() >= config.getMinimumPlayers()) {
                long duration = config.getDefaultDuration() > 0 ? config.getDefaultDuration() : 300L;
                if (createTournament(config.getAutoTournamentName(), duration)) {
                    if (!startTournament(config.getCountdownDuration())) {
                        stopTournament();
                    }
                    return;
                }
            }
            scheduleNextAutoTournament();
        }, delay);
    }

    private synchronized void tournamentFinished(Tournament tournament) {
        if (activeTournament == tournament && !shuttingDown) {
            scheduleNextAutoTournament();
        }
    }

    private void queueItemRewards(UUID playerId, List<ItemStack> rewards) {
        pendingItemRewards.computeIfAbsent(playerId, ignored -> new CopyOnWriteArrayList<>()).addAll(rewards);
    }

    private void deliverPendingItemRewards(Player player) {
        List<ItemStack> rewards = pendingItemRewards.remove(player.getUniqueId());
        if (rewards == null || rewards.isEmpty()) {
            return;
        }
        FoliaScheduler.runForEntity(plugin, player, () -> {
            for (ItemStack reward : new ArrayList<>(rewards)) {
                player.getInventory().addItem(reward).values().forEach(leftover ->
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            }
        }, () -> pendingItemRewards.computeIfAbsent(player.getUniqueId(), ignored -> new CopyOnWriteArrayList<>()).addAll(rewards));
    }
}

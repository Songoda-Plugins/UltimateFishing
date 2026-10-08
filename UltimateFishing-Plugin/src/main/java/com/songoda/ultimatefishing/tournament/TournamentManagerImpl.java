package com.songoda.ultimatefishing.tournament;

import com.songoda.ultimatefishing.utils.EconomyUtil;
import com.songoda.ultimatefishing.config.TournamentConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.rarity.Rarity;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;


@Component
public final class TournamentManagerImpl implements TournamentManager {
    @Inject private EconomyUtil economyUtil;
    @Inject private TournamentConfig tournamentConfig;
    @Inject private UltimateFishing plugin;
    private volatile Tournament activeTournament;
    private final Map<UUID, String> onlinePlayers = new ConcurrentHashMap<>();
    private volatile ScheduledTask autoStartTask;
    private volatile boolean shuttingDown;

    public void initializeOnlineCount() {
        onlinePlayers.clear();
        Bukkit.getOnlinePlayers().forEach(player -> FoliaScheduler.runForEntity(plugin, player,
                () -> playerJoined(player), () -> { }));
    }

    public void playerJoined(Player player) {
        onlinePlayers.put(player.getUniqueId(), player.getName());
    }

    public void playerLeft(Player player) {
        onlinePlayers.remove(player.getUniqueId());
    }

    public List<String> getOnlinePlayerNames() { return List.copyOf(onlinePlayers.values()); }
    public String getOnlinePlayerName(UUID playerId) { return onlinePlayers.get(playerId); }

    public synchronized boolean createTournament(String name, long duration) {
        if (shuttingDown || (activeTournament != null && activeTournament.getState() != Tournament.TournamentState.ENDED)) {
            return false;
        }
        activeTournament = new TournamentImpl(name, Math.max(1, duration), plugin, tournamentConfig, this::tournamentFinished, economyUtil);
        return true;
    }
    public synchronized boolean startTournament(int countdownSeconds) {
        var config = tournamentConfig;
        if (activeTournament == null || !config.isEnabled() || activeTournament.getState() != Tournament.TournamentState.WAITING || onlinePlayers.size() < config.getMinimumPlayers()) return false;
        activeTournament.startCountdown(Math.max(0, countdownSeconds));
        return true;
    }
    public synchronized boolean stopTournament() {
        if (activeTournament == null || activeTournament.getState() == Tournament.TournamentState.ENDED) return false;
        activeTournament.end();
        return true;
    }
    public void recordCatch(Player player, Rarity rarity) {
        Tournament tournament = activeTournament;
        if (tournament != null) {
            tournament.recordCatch(player, rarity);
        }
    }
    public boolean hasActiveTournament() { return activeTournament != null && activeTournament.getState() != Tournament.TournamentState.ENDED; }
    public boolean isInTournament(Player player) { return activeTournament != null && activeTournament.isParticipant(player.getUniqueId()); }
    public Tournament getActiveTournament() { return activeTournament; }
    public void startAutoTournamentSchedule() {
        if (tournamentConfig.isAutoStart()) {
            scheduleNextAutoTournament();
        }
    }

    public synchronized void shutdown() {
        shuttingDown = true;
        if (autoStartTask != null) {
            autoStartTask.cancel();
            autoStartTask = null;
        }
        if (activeTournament != null) {
            activeTournament.shutdown();
        }
    }

    private synchronized void scheduleNextAutoTournament() {
        if (autoStartTask != null) {
            autoStartTask.cancel();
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
}

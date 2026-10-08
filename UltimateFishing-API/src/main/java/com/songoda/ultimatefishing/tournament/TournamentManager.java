package com.songoda.ultimatefishing.tournament;

import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;
import com.songoda.ultimatefishing.rarity.Rarity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Public TournamentManager contract. Bukkit inputs must be accessed on their owning thread. */
public interface TournamentManager {

    /** Seeds participant-name snapshots through entity schedulers. */
    void initializeOnlineCount();

    /** Updates an owned player name snapshot. */
    void playerJoined(@NotNull Player player);

    /** Removes an online player. */
    void playerLeft(@NotNull Player player);

    /** Returns online-name snapshots. */
    @NotNull List<String> getOnlinePlayerNames();

    /** Returns a cached online name. */
    @Nullable String getOnlinePlayerName(@NotNull UUID playerId);

    /** Creates a tournament lasting duration seconds. */
    boolean createTournament(@NotNull String name, long duration);

    /** Starts the waiting tournament if configured requirements are met. */
    boolean startTournament(int countdownSeconds);

    /** Ends the current tournament. */
    boolean stopTournament();

    /** Records an owned player catch during an active tournament. */
    void recordCatch(@NotNull Player player, @NotNull Rarity rarity);

    /** Checks for a pending or active tournament. */
    boolean hasActiveTournament();

    /** Checks player participation. */
    boolean isInTournament(@NotNull Player player);

    /** Returns the current tournament. */
    @Nullable Tournament getActiveTournament();

    /** Schedules configured automatic tournaments. */
    void startAutoTournamentSchedule();

    /** Stops pending tournament work. */
    void shutdown();
}

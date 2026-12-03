package com.songoda.ultimatefishing.api.tournament;

import com.songoda.ultimatefishing.api.rarity.Rarity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Public Tournament contract. Bukkit inputs must be accessed on their owning thread.
 */
public interface Tournament {

    /**
     * Transitions a waiting tournament to countdown.
     */
    void startCountdown(int seconds);

    /**
     * Queues tournament completion on the global scheduler.
     */
    void end();

    /**
     * Records a catch on the player owner.
     */
    void recordCatch(@NotNull Player player, @NotNull Rarity rarity);

    /**
     * Returns participants ranked by points.
     */
    @NotNull List<TournamentParticipant> getTopParticipants(int count);

    /**
     * Returns participant records.
     */
    @NotNull List<TournamentParticipant> getAllParticipants();

    /**
     * Checks participant membership.
     */
    boolean isParticipant(@NotNull UUID uuid);

    /**
     * Returns a detached snapshot of the participant record.
     */
    @Nullable TournamentParticipant getParticipant(@NotNull UUID uuid);

    /**
     * Returns the tournament name.
     */
    @NotNull String getName();

    /**
     * Returns the lifecycle state.
     */
    @NotNull TournamentState getState();

    /**
     * Returns remaining active time in milliseconds.
     */
    long getRemainingTime();

    /**
     * Returns configured duration in seconds.
     */
    long getDuration();

    /**
     * Returns the participant count.
     */
    int getParticipantCount();

    /**
     * Cancels scheduled work without granting rewards.
     */
    void shutdown();

    /**
     * Tournament lifecycle states.
     */
    enum TournamentState {WAITING, COUNTDOWN, ACTIVE, ENDED}
}

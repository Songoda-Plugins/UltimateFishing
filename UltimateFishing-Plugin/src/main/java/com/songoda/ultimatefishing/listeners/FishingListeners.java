package com.songoda.ultimatefishing.listeners;

import com.songoda.core.vinject.annotation.RegisterListener;
import com.songoda.ultimatefishing.FishingHandler;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import net.vortexdevelopment.vinject.annotation.Inject;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@RegisterListener
public final class FishingListeners implements Listener {
    @Inject
    private FishingHandler fishingHandler;
    @Inject
    private TournamentManager tournamentManager;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        fishingHandler.processFishingEvent(event);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        tournamentManager.playerJoined(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tournamentManager.playerLeft(event.getPlayer());
        fishingHandler.playerLeft(event.getPlayer().getUniqueId());
    }
}

package com.songoda.ultimatefishing.api;

import com.songoda.core.vinject.annotation.Api;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.lootables.LootablesManager;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.Inject;

/**
 * Public service entrypoint, available after UltimateFishing enables.
 */
@Api
public final class UltimateFishingApi {

    @Inject
    @Getter
    private static RarityManager rarityManager;
    @Inject
    @Getter
    private static BaitManager baitManager;
    @Inject
    @Getter
    private static PlayerManager playerManager;
    @Inject
    @Getter
    private static LootablesManager lootablesManager;
    @Inject
    @Getter
    private static TournamentManager tournamentManager;

    private UltimateFishingApi() {
    }
}

package com.songoda.ultimatefishing.tournament;

import com.songoda.ultimatefishing.rarity.Rarity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TournamentParticipant {
    private final UUID playerUUID;
    private volatile String playerName;
    private final Map<String, Integer> catches = new HashMap<>();
    private int totalPoints = 0;
    private int totalCatches = 0;
    
    public TournamentParticipant(UUID playerUUID, String playerName) {
        this.playerUUID = playerUUID;
        this.playerName = playerName;
    }
    
    public synchronized void addCatch(Rarity rarity, int points) {
        String rarityName = rarity.getRarity();
        catches.put(rarityName, catches.getOrDefault(rarityName, 0) + 1);
        totalPoints += points;
        totalCatches++;
    }
    
    public UUID getPlayerUUID() {
        return playerUUID;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }
    
    public synchronized int getPoints() {
        return totalPoints;
    }
    
    public synchronized int getTotalCatches() {
        return totalCatches;
    }
    
    public synchronized Map<String, Integer> getCatches() {
        return new HashMap<>(catches);
    }

    /** Returns detached standings that cannot change when another catch is recorded. */
    public synchronized TournamentParticipant snapshot() {
        TournamentParticipant snapshot = new TournamentParticipant(playerUUID, playerName);
        snapshot.catches.putAll(catches);
        snapshot.totalPoints = totalPoints;
        snapshot.totalCatches = totalCatches;
        return snapshot;
    }
    
    public synchronized int getCatchCount(String rarity) {
        return catches.getOrDefault(rarity, 0);
    }
}

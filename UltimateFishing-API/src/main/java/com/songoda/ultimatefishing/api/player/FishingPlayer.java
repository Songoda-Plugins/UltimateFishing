package com.songoda.ultimatefishing.api.player;

import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FishingPlayer {

    private final UUID uniqueId;
    private final Map<String, Integer> caught = new ConcurrentHashMap<>();

    public FishingPlayer(@NotNull UUID uniqueId) {
        this.uniqueId = uniqueId;
    }

    public void addCatch(Rarity rarity) {
        addCatch(rarity, 1);
    }

    public void addCatch(Rarity rarity, int amount) {
        caught.merge(rarity.rarity(), amount, Integer::sum);
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public int getScore(RarityManager manager) {
        return caught.entrySet().stream().mapToInt(entry -> {
            Rarity rarity = manager.getRarity(entry.getKey());
            return rarity == null ? 0 : rarity.weight() * entry.getValue();
        }).sum();
    }

    public int getCaught(Rarity rarity) {
        return caught.getOrDefault(rarity.rarity(), 0);
    }

    public int getCaught(String rarity) {
        return caught.getOrDefault(rarity, 0);
    }

    public Map<String, Integer> getCaught() {
        return Map.copyOf(caught);
    }

    public void setCaught(String rarity, int amount) {
        caught.put(rarity, amount);
    }
}

package com.songoda.ultimatefishing.api.rarity;

public record Rarity(
        String rarity,
        String color,
        double chance,
        int weight,
        int extraHealth,
        double sellPrice,
        boolean broadcast,
        double lureChance,
        int tournamentValue
) {

    public Rarity(String rarity, String color, double chance, int weight, int extraHealth, double sellPrice, boolean broadcast, double lureChance) {
        this(rarity, color, chance, weight, extraHealth, sellPrice, broadcast, lureChance, 1);
    }

}

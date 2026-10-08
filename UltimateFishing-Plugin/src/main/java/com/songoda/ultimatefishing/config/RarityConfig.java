package com.songoda.ultimatefishing.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@YamlConfiguration(file = "rarity.yml")
public final class RarityConfig {
    @Comment("The different levels of fish rarity.")
    @Key("Rarity")
    private Map<String, RarityDefinition> rarities = new LinkedHashMap<>();

    @Getter
    @YamlItem
    public static final class RarityDefinition {
        private String color = "7";
        private double chance = 50;
        private int weight = 25;
        @Key("Extra Health")
        private int extraHealth;
        @Key("Sell Price")
        private double sellPrice = 19.99;
        private boolean broadcast;
        @Key("Lure Chance Change")
        private double lureChanceChange;
        @Key("Tournament Value")
        private int tournamentValue = 1;
    }
}

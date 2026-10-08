package com.songoda.ultimatefishing.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@YamlConfiguration(file = "bait.yml")
public final class BaitConfig {
    @Comment("Baits are named entries. Their identifiers are preserved from the legacy configuration.")
    @Key("Bait")
    private Map<String, BaitDefinition> baits = new LinkedHashMap<>();

    @Getter
    @YamlItem
    public static final class BaitDefinition {
        private String color = "7";
        private Material material = Material.STRING;
        @Key("Sell Price")
        private double sellPrice = 4.99;
        private int uses = 3;
        private List<String> target = List.of("TINY", "NORMAL");
        @Key("Bonus Chance")
        private double bonusChance;
        @Key("Critical Chance")
        private double criticalChance;
        private boolean enchanted;
    }
}

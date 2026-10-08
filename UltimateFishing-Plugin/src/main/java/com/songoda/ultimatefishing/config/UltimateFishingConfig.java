package com.songoda.ultimatefishing.config;

import lombok.Getter;
import lombok.Setter;
import net.vortexdevelopment.vinject.annotation.yaml.Comment;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@YamlConfiguration(file = "config.yml")
public final class UltimateFishingConfig {

    @Comment("UltimateFishing gameplay settings.")
    @Key("Main.Default Critical Cast Chance")
    private double criticalChance = 5;
    @Key("Main.Critical Cast Cooldown")
    private long criticalCooldown = 30;
    @Key("Main.Critical Cast Expire")
    private boolean criticalCastExpire;
    @Key("Main.Critical Drop Multiplier")
    private int criticalDropMultiplier = 3;
    @Key("Main.Play Bell Sound On Bite")
    private boolean bellOnBite = true;
    @Key("Main.Fish Rarity")
    private boolean fishRarity = true;
    @Key("Main.No Bait No Rarity")
    private boolean noBaitNoRarity;
    @Key("Main.Bait On Rod.Displayname")
    private boolean baitOnRodWithDisplayName = true;
    @Key("Main.Bait On Rod.Lore")
    private boolean baitOnRodWithLore = true;
    @Key("Main.Bait On Rod.Enchants")
    private boolean baitOnRodWithEnchants = true;
    @Key("Main.Economy")
    private String economy = "Vault";
    @Key("AFK.Challenges")
    private boolean afkChallenges = true;
    @Key("AFK.Trigger Amount")
    private int afkTrigger = 6;
    @Key("AFK.Mob List")
    private List<String> afkMobs = new ArrayList<>(List.of("SKELETON", "ZOMBIE"));
    @Key("System.Language Mode")
    private String languageMode = "en_US";
    @Key("Interfaces.Back Item")
    private String backItem = "ARROW";
    @Key("Interfaces.Next Item")
    private String nextItem = "ARROW";
    @Key("Interfaces.Glass Type 1")
    private String glassType1 = "GRAY_STAINED_GLASS_PANE";
    @Key("Interfaces.Glass Type 2")
    private String glassType2 = "BLUE_STAINED_GLASS_PANE";
    @Key("Interfaces.Glass Type 3")
    private String glassType3 = "LIGHT_BLUE_STAINED_GLASS_PANE";
}

package com.songoda.ultimatefishing.config;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.List;

@Getter
@YamlConfiguration(file = "tournament.yml")
public final class TournamentConfig {
    @Key("Tournament.Enabled")
    private boolean enabled = true;
    @Key("Tournament.Minimum Players")
    private int minimumPlayers = 2;
    @Key("Tournament.Default Duration")
    private int defaultDuration = 300;
    @Key("Tournament.Countdown Duration")
    private int countdownDuration = 60;
    @Key("Tournament.Auto Start.Enabled")
    private boolean autoStart = true;
    @Key("Tournament.Auto Start.Min Interval")
    private int minInterval = 30;
    @Key("Tournament.Auto Start.Max Interval")
    private int maxInterval = 60;
    @Key("Tournament.Auto Start.Name")
    private String autoTournamentName = "Auto Tournament";
    @Key("Tournament.Rewards.Enabled")
    private boolean rewardsEnabled = true;
    @Key("Tournament.Rewards.First Place.Economy Amount")
    private double firstPlaceReward = 1000;
    @Key("Tournament.Rewards.First Place.Type")
    private String firstPlaceRewardType = "ECONOMY";
    @Key("Tournament.Rewards.First Place.Items")
    private List<String> firstPlaceItems = List.of("DIAMOND:5", "EMERALD:10");
    @Key("Tournament.Rewards.Second Place.Economy Amount")
    private double secondPlaceReward = 500;
    @Key("Tournament.Rewards.Second Place.Type")
    private String secondPlaceRewardType = "ECONOMY";
    @Key("Tournament.Rewards.Second Place.Items")
    private List<String> secondPlaceItems = List.of("GOLD_INGOT:10");
    @Key("Tournament.Rewards.Third Place.Economy Amount")
    private double thirdPlaceReward = 250;
    @Key("Tournament.Rewards.Third Place.Type")
    private String thirdPlaceRewardType = "ECONOMY";
    @Key("Tournament.Rewards.Third Place.Items")
    private List<String> thirdPlaceItems = List.of("IRON_INGOT:15");
}

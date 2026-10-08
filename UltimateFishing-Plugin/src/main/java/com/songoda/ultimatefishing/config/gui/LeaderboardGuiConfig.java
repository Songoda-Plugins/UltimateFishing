package com.songoda.ultimatefishing.config.gui;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@YamlConfiguration(file = "gui/leaderboard.yml")
public final class LeaderboardGuiConfig {
    @Key("Title")
    private String title;
    @Key("Rows")
    private int rows = 6;
    @Key("Filler")
    private String filler = "BLUE_STAINED_GLASS_PANE";
    @Key("Corner Filler")
    private String cornerFiller = "BLUE_STAINED_GLASS_PANE";
    @Key("Items")
    private Map<String, GuiItemConfig> items = new LinkedHashMap<>();
}

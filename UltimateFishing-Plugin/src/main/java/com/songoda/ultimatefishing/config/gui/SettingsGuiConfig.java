package com.songoda.ultimatefishing.config.gui;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlConfiguration;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@YamlConfiguration(file = "gui/settings.yml")
public final class SettingsGuiConfig {
    @Key("Title")
    private String title;
    @Key("Rows")
    private int rows = 6;
    @Key("Filler")
    private String filler = "GRAY_STAINED_GLASS_PANE";
    @Key("Items")
    private Map<String, GuiItemConfig> items = new LinkedHashMap<>();
}

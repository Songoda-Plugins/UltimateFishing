package com.songoda.ultimatefishing.config.gui;

import lombok.Getter;
import net.vortexdevelopment.vinject.annotation.yaml.Key;
import net.vortexdevelopment.vinject.annotation.yaml.YamlItem;

import java.util.List;

@Getter
@YamlItem
public final class GuiItemConfig {
    @Key("X")
    private int x;
    @Key("Y")
    private int y;
    @Key("Material")
    private String material;
    @Key("Off Material")
    private String offMaterial;
    @Key("Name")
    private String name;
    @Key("Lore")
    private List<String> lore = List.of();
    @Key("Action")
    private String action;
    @Key("Left Action")
    private String leftAction;
    @Key("Right Action")
    private String rightAction;
    @Key("Condition")
    private String condition;
}

package com.songoda.ultimatefishing.api.lootables;

import org.bukkit.inventory.ItemStack;

public record Drop(ItemStack itemStack, String command, int xp) {

    public Drop(ItemStack itemStack, String command) {
        this(itemStack, command, 0);
    }
}

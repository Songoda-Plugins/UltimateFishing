package com.songoda.ultimatefishing.lootables;

import com.google.gson.Gson;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyLootTableCompatibilityTest {
    @Test
    void recreatesTheLegacyNormalLootDefaults() {
        LootablesManagerImpl.LootTable table = LootablesManagerImpl.defaultNormalTable();

        assertEquals("NORMAL", table.type);
        assertEquals(1, table.loot.size());
        LootablesManagerImpl.LootDefinition root = table.loot.get(0);
        assertEquals(1, root.childLootDropCountMin);
        assertEquals(1, root.childLootDropCountMax);
        assertEquals(21, root.childLoot.size());
        assertEquals("COD", root.childLoot.get(0).type);
        assertEquals(51.0, root.childLoot.get(0).chance);
        assertEquals("COOKED_COD", root.childLoot.get(0).burnedType);
        assertEquals("BOOK", root.childLoot.get(5).type);
        assertEquals(26, root.childLoot.get(5).enchantments.get("RANDOM"));
        assertEquals(10, root.childLoot.get(5).damageMin);
        assertEquals(100, root.childLoot.get(5).damageMax);
        assertEquals("TRIPWIRE_HOOK", root.childLoot.get(20).type);
    }

    @Test
    void readsLegacyLootTableFieldsAndNestedOutcomes() throws Exception {
        try (var input = getClass().getResourceAsStream("/legacy-lootables/NORMAL.json")) {
            assertNotNull(input);
            LootablesManagerImpl.LootTable table = LootablesManagerImpl.parseTable(new Gson(),
                    new InputStreamReader(input, StandardCharsets.UTF_8));

            assertEquals("NORMAL", table.type);
            assertEquals(1, table.loot.size());
            LootablesManagerImpl.LootDefinition fish = table.loot.get(0);
            assertEquals("COD", fish.type);
            assertEquals("COOKED_COD", fish.burnedType);
            assertEquals("&bLegacy fish", fish.name);
            assertEquals("&7Caught from the original table", fish.lore.get(0));
            assertEquals(2, fish.enchantments.get("LUCK"));
            assertEquals(51.0, fish.chance);
            assertEquals(2, fish.min);
            assertEquals(4, fish.max);
            assertEquals(50.8, fish.enchantmentChanceOverrides.get("LUCK:2"));
            assertEquals(10, fish.damageMin);
            assertEquals(100, fish.damageMax);
            assertFalse(fish.allowLooting);
            assertEquals(0.5, fish.lootingChanceIncrease);
            assertEquals(EntityType.PLAYER, fish.onlyDropFor.get(0));
            assertEquals(1, fish.childLootDropCountMin);
            assertEquals(2, fish.childLootDropCountMax);
            assertFalse(fish.requireCharged);
            assertEquals("give %player% diamond", fish.childLoot.get(1).command);
            assertEquals(5, fish.childLoot.get(2).xp);
            assertTrue(fish.childLoot.get(2).requireCharged);
        }
    }
}

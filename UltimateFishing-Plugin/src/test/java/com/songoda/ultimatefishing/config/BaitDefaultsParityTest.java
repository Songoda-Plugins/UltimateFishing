package com.songoda.ultimatefishing.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaitDefaultsParityTest {
    @Test
    void preservesLegacyBaitBehaviorForFreshInstallDefaults() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/bait.yml")) {
            YamlConfiguration resource = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));

            assertEquals(100, resource.getDouble("Bait.Worms.Bonus Chance"));
            assertEquals(0, resource.getDouble("Bait.Worms.Critical Chance"));
            assertEquals(3, resource.getInt("Bait.Worms.Uses"));
            assertEquals(List.of("Tiny", "Normal"), resource.getStringList("Bait.Worms.Target"));
            assertFalse(resource.getBoolean("Bait.Worms.Enchanted"));

            assertEquals(15, resource.getDouble("Bait.Super Worms.Bonus Chance"));
            assertEquals(15, resource.getDouble("Bait.Super Worms.Critical Chance"));
            assertEquals(List.of("Large"), resource.getStringList("Bait.Super Worms.Target"));

            assertEquals(25, resource.getDouble("Bait.Ultra Worms.Bonus Chance"));
            assertEquals(20, resource.getDouble("Bait.Ultra Worms.Critical Chance"));
            assertEquals(List.of("Huge"), resource.getStringList("Bait.Ultra Worms.Target"));
            assertTrue(resource.getBoolean("Bait.Ultra Worms.Enchanted"));
        }
    }
}

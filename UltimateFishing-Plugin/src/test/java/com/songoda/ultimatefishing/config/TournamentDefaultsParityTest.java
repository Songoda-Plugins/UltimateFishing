package com.songoda.ultimatefishing.config;

import net.vortexdevelopment.vinject.annotation.component.Root;
import net.vortexdevelopment.vinject.database.Database;
import net.vortexdevelopment.vinject.database.repository.RepositoryContainer;
import net.vortexdevelopment.vinject.di.ConfigurationContainer;
import net.vortexdevelopment.vinject.di.DependencyContainer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TournamentDefaultsParityTest {
    @TempDir
    Path tempDir;

    @Test
    void preservesLegacyItemPrizeDefaultsInTheBeanAndResource() throws Exception {
        ConfigurationContainer.setRootDirectory(tempDir);
        Database database = new Database();
        RepositoryContainer repositoryContainer = new RepositoryContainer(database);
        DependencyContainer container = null;
        try (InputStream stream = getClass().getResourceAsStream("/tournament.yml")) {
            container = new DependencyContainer(
                    TestRoot.class.getAnnotation(Root.class), TestRoot.class, null, database, repositoryContainer, null);
            TournamentConfig config = container.getDependency(TournamentConfig.class);
            YamlConfiguration resource = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));

            List<String> firstPlaceItems = List.of("DIAMOND:5", "EMERALD:10");
            List<String> secondPlaceItems = List.of("GOLD_INGOT:10");
            List<String> thirdPlaceItems = List.of("IRON_INGOT:15");

            assertEquals(firstPlaceItems, config.getFirstPlaceItems());
            assertEquals(secondPlaceItems, config.getSecondPlaceItems());
            assertEquals(thirdPlaceItems, config.getThirdPlaceItems());
            assertEquals(firstPlaceItems, resource.getStringList("Tournament.Rewards.First Place.Items"));
            assertEquals(secondPlaceItems, resource.getStringList("Tournament.Rewards.Second Place.Items"));
            assertEquals(thirdPlaceItems, resource.getStringList("Tournament.Rewards.Third Place.Items"));
        } finally {
            if (container != null) {
                container.release();
            }
            ConfigurationContainer.setRootDirectory((Path) null);
        }
    }

    @Root(packageName = "com.songoda.ultimatefishing.config", createInstance = false)
    static final class TestRoot {
    }
}

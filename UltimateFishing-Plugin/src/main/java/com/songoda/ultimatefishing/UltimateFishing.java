package com.songoda.ultimatefishing;

import com.songoda.core.SongodaPlugin;
import com.songoda.core.hooks.plugin.playerpoints.PlayerPointsHook;
import com.songoda.core.hooks.plugin.reserve.ReserveHook;
import com.songoda.core.hooks.plugin.vault.EconomyHook;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.bait.BaitImpl;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.lootables.LootablesManager;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import com.songoda.ultimatefishing.config.BaitConfig;
import com.songoda.ultimatefishing.config.LegacyDatabaseConfigMigration;
import com.songoda.ultimatefishing.config.LegacyGuiLocaleMigration;
import com.songoda.ultimatefishing.config.LegacyGuiStyleMigration;
import com.songoda.ultimatefishing.config.LegacyLocaleMigration;
import com.songoda.ultimatefishing.config.LegacySettingsMigration;
import com.songoda.ultimatefishing.config.RarityConfig;
import com.songoda.ultimatefishing.config.TournamentConfig;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import com.songoda.ultimatefishing.config.gui.BaitShopGuiConfig;
import com.songoda.ultimatefishing.config.gui.LeaderboardGuiConfig;
import com.songoda.ultimatefishing.config.gui.SellGuiConfig;
import com.songoda.ultimatefishing.config.gui.SettingsGuiConfig;
import com.songoda.ultimatefishing.database.LegacyCaughtMigration;
import com.songoda.ultimatefishing.tasks.BaitParticleTask;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Root;
import net.vortexdevelopment.vinject.annotation.template.TemplateDependency;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Root(
        packageName = "com.songoda.ultimatefishing",
        createInstance = false,
        templateDependencies = @TemplateDependency(groupId = "com.songoda", artifactId = "SongodaCore", version = "5.0.0-SNAPSHOT")
)
public final class UltimateFishing extends SongodaPlugin {
    @Inject
    private UltimateFishingConfig settings;
    @Inject
    private RarityConfig rarityConfig;
    @Inject
    private BaitConfig baitConfig;
    @Inject
    private TournamentConfig tournamentConfig;
    @Inject
    private BaitShopGuiConfig baitShopGuiConfig;
    @Inject
    private LeaderboardGuiConfig leaderboardGuiConfig;
    @Inject
    private SellGuiConfig sellGuiConfig;
    @Inject
    private SettingsGuiConfig settingsGuiConfig;
    @Inject
    private RarityManager rarityManager;
    @Inject
    private BaitManager baitManager;
    @Inject
    private PlayerManager playerManager;
    @Inject
    private LootablesManager lootablesManager;
    @Inject
    private TournamentManager tournamentManager;
    @Inject
    private FishingHandler fishingHandler;
    @Inject
    private BaitParticleTask baitParticleTask;


    @Override
    protected void verifyLicense() {
    }

    @Override
    public void onPreComponentLoad() {
        Lang.initializeEarly();
    }

    @Override
    public void onPluginLoad() {
        try {
            LegacyDatabaseConfigMigration.migrate(getDataFolder().toPath().resolve("database.yml"));
        } catch (IOException exception) {
            getLogger().severe("Could not migrate the legacy SQLite database setting. The original database.yml was left in place: " + exception.getMessage());
        }
        initDatabase(new LegacyCaughtMigration());
    }

    @Override
    protected void onPluginEnable() {
        initializeEconomyHooks();
        migrateLegacySettings();
        migrateLegacyGuiStyle();
        migrateLegacyLocale();
        tournamentManager.initializeOnlineCount();
        tournamentManager.startAutoTournamentSchedule();
        loadRarities();
        loadBaits();
        lootablesManager.load();
        playerManager.load();
    }

    private void migrateLegacySettings() {
        Path configPath = getDataFolder().toPath().resolve("config.yml");
        try {
            boolean migrated = LegacySettingsMigration.migrate(configPath, this::isEconomyProviderAvailable);
            if (migrated) {
                runReloadHooks();
            }
        } catch (IOException exception) {
            getLogger().severe("Could not migrate legacy settings. The original config was left in place: " + exception.getMessage());
        }
    }

    private void migrateLegacyLocale() {
        String languageMode = settings.getLanguageMode();
        if (languageMode == null || !languageMode.matches("[A-Za-z0-9_-]+")) {
            return;
        }
        try (var legacyDefaults = getResource("migration/en_US.lang"); var legacyGuiDefaults = getResource("migration/en_US.lang");
             var currentDefaults = getResource("lang.yml");
             var sellDefaults = getResource("gui/sell.yml"); var baitShopDefaults = getResource("gui/bait-shop.yml");
             var leaderboardDefaults = getResource("gui/leaderboard.yml")) {
            boolean localeMigrated = LegacyLocaleMigration.migrate(
                    getDataFolder().toPath().resolve(languageMode + ".lang"),
                    getDataFolder().toPath().resolve("lang.yml"), legacyDefaults, currentDefaults);
            boolean guiMigrated = LegacyGuiLocaleMigration.migrate(
                    getDataFolder().toPath().resolve(languageMode + ".lang"),
                    getDataFolder().toPath().resolve("gui"), legacyGuiDefaults,
                    java.util.Map.of("sell.yml", sellDefaults, "bait-shop.yml", baitShopDefaults,
                            "leaderboard.yml", leaderboardDefaults));
            if (localeMigrated || guiMigrated) {
                runReloadHooks();
            }
        } catch (IOException exception) {
            getLogger().severe("Could not migrate legacy locale values. The original locale file was left in place: " + exception.getMessage());
        }
    }

    private void migrateLegacyGuiStyle() {
        try (var sellDefaults = getResource("gui/sell.yml"); var baitDefaults = getResource("gui/bait-shop.yml");
             var leaderboardDefaults = getResource("gui/leaderboard.yml")) {
            boolean migrated = LegacyGuiStyleMigration.migrate(getDataFolder().toPath().resolve("config.yml"),
                    getDataFolder().toPath().resolve("gui"), Map.of("sell.yml", sellDefaults,
                            "bait-shop.yml", baitDefaults, "leaderboard.yml", leaderboardDefaults));
            if (migrated) {
                runReloadHooks();
            }
        } catch (IOException exception) {
            getLogger().severe("Could not import legacy interface materials: " + exception.getMessage());
        }
    }

    private boolean isEconomyProviderAvailable(String provider) {
        return switch (provider) {
            case "Vault" -> hasVaultApi() && EconomyHook.getEconomy().isPresent();
            case "Reserve" -> getServer().getPluginManager().isPluginEnabled(provider)
                    && ReserveHook.getEconomy().isPresent();
            case "PlayerPoints" -> getServer().getPluginManager().isPluginEnabled(provider)
                    && PlayerPointsHook.getEconomy().isPresent();
            default -> false;
        };
    }

    private void initializeEconomyHooks() {
        if (hasVaultApi()) {
            EconomyHook.init();
        }
        if (getServer().getPluginManager().isPluginEnabled("Reserve")) {
            ReserveHook.init();
        }
        if (getServer().getPluginManager().isPluginEnabled("PlayerPoints")) {
            PlayerPointsHook.init();
        }
    }

    private boolean hasVaultApi() {
        try {
            Class.forName("net.milkbowl.vault.economy.Economy", false, getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }

    @Override
    protected @Nullable Integer getBstatsPluginId() {
        return 5188;
    }

    @Override
    protected void onPluginDisable() {
        if (baitParticleTask != null) {
            baitParticleTask.shutdown();
        }
        if (playerManager != null) {
            playerManager.save();
        }
        if (tournamentManager != null) {
            tournamentManager.shutdown();
        }
    }

    public void loadRarities() {
        List<Rarity> loaded = new ArrayList<>();
        for (Map.Entry<String, RarityConfig.RarityDefinition> entry : rarityConfig.getRarities().entrySet()) {
            RarityConfig.RarityDefinition value = entry.getValue();
            loaded.add(new Rarity(entry.getKey(), value.getColor(), value.getChance(), value.getWeight(), value.getExtraHealth(),
                    value.getSellPrice(), value.isBroadcast(), value.getLureChanceChange(), value.getTournamentValue()));
        }
        rarityManager.replaceRarities(loaded);
    }

    public void loadBaits() {
        List<Bait> loaded = new ArrayList<>();
        for (Map.Entry<String, BaitConfig.BaitDefinition> entry : baitConfig.getBaits().entrySet()) {
            BaitConfig.BaitDefinition value = entry.getValue();
            List<Rarity> targets = value.getTarget().stream().map(rarityManager::getRarity).filter(java.util.Objects::nonNull).toList();
            loaded.add(new BaitImpl(entry.getKey(), value.getColor(), value.getMaterial(), value.getSellPrice(), value.getUses(), targets,
                    value.getBonusChance(), value.isEnchanted(), value.getCriticalChance(), settings, baitManager));
        }
        baitManager.replaceBaits(loaded);
    }

    public void reload() {
        runReloadHooks();
        loadRarities();
        loadBaits();
        lootablesManager.load();
    }

}

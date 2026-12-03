package com.songoda.ultimatefishing.lootables;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.songoda.core.compatibility.EnchantmentResolver;
import com.songoda.ultimatefishing.UltimateFishing;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.lootables.Drop;
import com.songoda.ultimatefishing.api.lootables.LootablesManager;
import com.songoda.ultimatefishing.api.player.PlayerManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Component
public final class LootablesManagerImpl implements LootablesManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @Inject
    private RarityManager rarityManager;

    @Inject
    private PlayerManager playerManager;

    @Inject
    private UltimateFishingConfig settings;

    @Inject
    private UltimateFishing plugin;

    private volatile Map<String, LootTable> lootTables = new ConcurrentHashMap<>();

    private static Enchantment enchantment(String name) {
        String key = switch (name.toUpperCase(java.util.Locale.ROOT)) {
            case "LUCK" -> "luck_of_the_sea";
            case "DURABILITY" -> "unbreaking";
            case "PROTECTION_ENVIRONMENTAL" -> "protection";
            case "PROTECTION_FIRE" -> "fire_protection";
            case "PROTECTION_FALL" -> "feather_falling";
            case "PROTECTION_EXPLOSIONS" -> "blast_protection";
            case "PROTECTION_PROJECTILE" -> "projectile_protection";
            case "OXYGEN" -> "respiration";
            case "WATER_WORKER" -> "aqua_affinity";
            case "DAMAGE_ALL" -> "sharpness";
            case "DAMAGE_UNDEAD" -> "smite";
            case "DAMAGE_ARTHROPODS" -> "bane_of_arthropods";
            case "KNOCKBACK" -> "knockback";
            case "FIRE_ASPECT" -> "fire_aspect";
            case "LOOT_BONUS_MOBS" -> "looting";
            case "SWEEPING_EDGE" -> "sweeping_edge";
            case "DIG_SPEED" -> "efficiency";
            case "SILK_TOUCH" -> "silk_touch";
            case "LOOT_BONUS_BLOCKS" -> "fortune";
            case "ARROW_DAMAGE" -> "power";
            case "ARROW_KNOCKBACK" -> "punch";
            case "ARROW_FIRE" -> "flame";
            case "ARROW_INFINITE" -> "infinity";
            case "LUCK_OF_THE_SEA" -> "luck_of_the_sea";
            default -> name.toLowerCase(java.util.Locale.ROOT);
        };
        return EnchantmentResolver.resolve(key);
    }

    private static String legacyEnchantmentName(Enchantment enchantment) {
        return switch (enchantment.getKey().getKey()) {
            case "luck_of_the_sea" -> "LUCK";
            case "unbreaking" -> "DURABILITY";
            case "looting" -> "LOOT_BONUS_MOBS";
            default -> enchantment.getKey().getKey().toUpperCase(java.util.Locale.ROOT);
        };
    }

    private static Material material(String name) {
        if (name == null) {
            return null;
        }
        Material material = Material.matchMaterial(name);
        if (material == null) {
            material = Material.matchMaterial(name.replace(' ', '_'));
        }
        return material;
    }

    private static int randomInclusive(Integer min, Integer max) {
        if (min == null || max == null) {
            return 0;
        }
        int lower = Math.min(min, max);
        int upper = Math.max(min, max);
        return ThreadLocalRandom.current().nextInt(lower, upper + 1);
    }

    private static boolean roll(double chance) {
        return chance >= 100 || ThreadLocalRandom.current().nextDouble(100) < chance;
    }

    private static boolean isFish(Material material) {
        return material == Material.COD || material == Material.SALMON || material == Material.PUFFERFISH
                || material == Material.TROPICAL_FISH;
    }

    private static int enchantmentLevel(ItemStack item, String key) {
        if (item == null) {
            return 0;
        }
        Enchantment enchantment = EnchantmentResolver.resolve(key);
        return enchantment == null ? 0 : item.getEnchantmentLevel(enchantment);
    }

    static LootTable defaultNormalTable() {
        LootDefinition root = new LootDefinition();
        root.childLootDropCountMin = 1;
        root.childLootDropCountMax = 1;
        root.childLoot = new ArrayList<>();
        root.childLoot.add(defaultLoot("COD", 51, "COOKED_COD", null, 50.9, 50.8, 50.7));
        root.childLoot.add(defaultLoot("SALMON", 21.2, "COOKED_SALMON", null, 21.2, 21.2, 21.1));
        root.childLoot.add(defaultLoot("TROPICAL_FISH", 1.7, null, null));
        root.childLoot.add(defaultLoot("PUFFERFISH", 11.1, null, null, 11, 11, 11));
        root.childLoot.add(defaultLoot("BOW", .7, null, 26, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("BOOK", .7, null, 26, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("FISHING_ROD", .7, null, 26, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("NAME_TAG", .7, null, null, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("NAUTILUS_SHELL", .7, null, null, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("SADDLE", .7, null, null, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("LILY_PAD", .7, null, null, 1, 1.3, 1.6));
        root.childLoot.add(defaultLoot("BOWL", 1.2, null, null, 1, .7, .5));
        LootDefinition wornRod = defaultLoot("FISHING_ROD", .2, null, null, .2, .1, .1);
        wornRod.damageMin = 10;
        wornRod.damageMax = 100;
        root.childLoot.add(wornRod);
        LootDefinition leather = defaultLoot("LEATHER", 1.2, null, null, 1, .7, .5);
        leather.damageMin = 10;
        leather.damageMax = 100;
        root.childLoot.add(leather);
        LootDefinition leatherBoots = defaultLoot("LEATHER_BOOTS", 1.2, null, null, 1, .7, .5);
        leatherBoots.damageMin = 10;
        leatherBoots.damageMax = 100;
        root.childLoot.add(leatherBoots);
        root.childLoot.add(defaultLoot("ROTTEN_FLESH", 1.2, null, null, 1, .7, .5));
        root.childLoot.add(defaultLoot("STICK", .6, null, null, .5, .4, .3));
        root.childLoot.add(defaultLoot("STRING", .6, null, null, .5, .4, .3));
        root.childLoot.add(defaultLoot("BONE", 1.2, null, null, 1, .7, .5));
        root.childLoot.add(defaultLoot("INK_SAC", .1, null, null));
        root.childLoot.add(defaultLoot("TRIPWIRE_HOOK", 1.2, null, null, 1, .7, .5));
        LootTable table = new LootTable();
        table.type = "NORMAL";
        table.loot = List.of(root);
        return table;
    }

    static LootTable parseTable(Gson gson, java.io.Reader reader) {
        return gson.fromJson(reader, LootTable.class);
    }

    private static LootDefinition defaultLoot(String type, double chance, String burnedType, Integer randomEnchantLevel,
                                              double... enchantOverrides) {
        LootDefinition loot = new LootDefinition();
        loot.type = type;
        loot.chance = chance;
        loot.burnedType = burnedType;
        if (randomEnchantLevel != null) {
            loot.enchantments = Map.of("RANDOM", randomEnchantLevel);
            loot.damageMin = 10;
            loot.damageMax = 100;
        }
        if (enchantOverrides.length > 0) {
            loot.enchantmentChanceOverrides = Map.of("LUCK:1", enchantOverrides[0], "LUCK:2", enchantOverrides[1],
                    "LUCK:3", enchantOverrides[2]);
        }
        return loot;
    }

    public void load() {
        Path directory = plugin.getDataFolder().toPath().resolve("lootables");
        try {
            Files.createDirectories(directory);
            Path normalTable = directory.resolve("normal.json");
            if (Files.notExists(normalTable)) {
                Files.writeString(normalTable, GSON.toJson(defaultNormalTable()), StandardCharsets.UTF_8);
            }
            Map<String, LootTable> loaded = new ConcurrentHashMap<>();
            try (var files = Files.list(directory)) {
                files.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(path -> {
                    try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                        LootTable table = parseTable(GSON, reader);
                        if (table != null && table.type != null && table.loot != null && !table.loot.isEmpty()) {
                            loaded.put(table.type.toUpperCase(java.util.Locale.ROOT), table);
                        }
                    } catch (IOException | RuntimeException exception) {
                        plugin.getLogger().warning("Could not load loot table " + path.getFileName() + ": " + exception.getMessage());
                    }
                });
            }
            lootTables = Map.copyOf(loaded);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not load fishing loot tables: " + exception.getMessage());
        }
    }

    public @NotNull List<Drop> getDrops(@NotNull Player player, @NotNull ItemStack rod, Bait bait) {
        LootTable table = lootTables.get("NORMAL");
        if (table == null) {
            return List.of();
        }
        int looting = enchantmentLevel(rod, "looting");
        int lure = enchantmentLevel(rod, "lure");
        double rerollChance = looting <= 0 ? 0 : (looting / (looting + 1.0)) * 100;
        List<Drop> drops = new ArrayList<>();
        for (LootDefinition loot : table.loot) {
            drops.addAll(runLoot(loot, rod, rerollChance, looting, EntityType.PLAYER, false, false));
        }
        if (settings.isFishRarity()) {
            for (Drop drop : drops) {
                ItemStack item = drop.itemStack();
                if (item == null || !isFish(item.getType())) {
                    continue;
                }
                Rarity rarity = chooseRarity(player, bait, lure);
                if (rarity == null) {
                    continue;
                }
                ItemMeta meta = item.getItemMeta();
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.translateAlternateColorCodes('&', "&" + rarity.color() + rarity.rarity()));
                if (meta.hasLore()) {
                    lore.addAll(Objects.requireNonNull(meta.getLore()));
                }
                meta.setLore(lore);
                meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "rarity"), PersistentDataType.STRING, rarity.rarity());
                item.setItemMeta(meta);
                playerManager.recordCatch(player, rarity);
            }
        }
        return drops;
    }

    private List<Drop> runLoot(LootDefinition loot, ItemStack rod, double rerollChance, int looting,
                               EntityType looter, boolean burning, boolean charged) {
        if (loot == null) {
            return List.of();
        }
        double chance = loot.chance;
        if (loot.enchantmentChanceOverrides != null && rod != null && loot.enchantments != null) {
            for (Map.Entry<Enchantment, Integer> held : rod.getEnchantments().entrySet()) {
                String key = legacyEnchantmentName(held.getKey()) + ":" + held.getValue();
                Double override = loot.enchantmentChanceOverrides.get(key);
                if (loot.enchantments.containsKey(key) && override != null && override > chance) {
                    chance = override;
                }
            }
        }
        chance += loot.lootingChanceIncrease == null ? 1 : loot.lootingChanceIncrease * looting;
        if (!roll(chance) && !(roll(rerollChance) && roll(chance))) {
            return List.of();
        }
        if ((loot.onlyDropFor != null && !loot.onlyDropFor.isEmpty() && !loot.onlyDropFor.contains(looter))
                || (!charged && loot.requireCharged)) {
            return List.of();
        }
        List<Drop> drops = new ArrayList<>();
        if (loot.childLoot != null && !loot.childLoot.isEmpty()) {
            List<LootDefinition> children = new ArrayList<>(loot.childLoot);
            Collections.shuffle(children);
            int desired = randomInclusive(loot.childLootDropCountMin, loot.childLootDropCountMax);
            int successes = 0;
            outer:
            for (int attempt = 0; attempt < 100; attempt++) {
                for (LootDefinition child : children) {
                    if (successes >= desired) {
                        break outer;
                    }
                    List<Drop> childDrops = runLoot(child, rod, rerollChance, looting, looter, burning, charged);
                    if (!childDrops.isEmpty()) {
                        successes++;
                    }
                    drops.addAll(childDrops);
                }
            }
        }
        if (loot.type == null && loot.command == null && loot.xp == 0) {
            return drops;
        }
        int amount = randomInclusive(loot.min, loot.max) + (loot.allowLooting ? looting : 0);
        if (amount <= 0) {
            return drops;
        }
        if (loot.type != null) {
            Material material = material(loot.type);
            Material burnedMaterial = material(loot.burnedType);
            if (material != null) {
                ItemStack item = new ItemStack(burning && burnedMaterial != null ? burnedMaterial : material, amount);
                ItemMeta meta = item.getItemMeta();
                if (loot.name != null) {
                    meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', loot.name));
                }
                if (loot.lore != null) {
                    meta.setLore(loot.lore.stream().map(line -> ChatColor.translateAlternateColorCodes('&', line)).toList());
                }
                item.setItemMeta(meta);
                item = applyEnchantments(item, loot.enchantments);
                if (loot.damageMin != null && loot.damageMax != null && loot.damageMin != 0 && loot.damageMax != 0
                        && item.getType().getMaxDurability() > 0) {
                    short max = item.getType().getMaxDurability();
                    short min = (short) (max * 0.1f);
                    item.setDurability((short) ThreadLocalRandom.current().nextInt(min, max + 1));
                }
                drops.add(new Drop(item, null, 0));
            }
        }
        if (loot.command != null) {
            for (int index = 0; index < amount; index++) {
                drops.add(new Drop(null, loot.command, 0));
            }
        }
        if (loot.xp != 0) {
            for (int index = 0; index < amount; index++) {
                drops.add(new Drop(null, null, loot.xp));
            }
        }
        return drops;
    }

    private ItemStack applyEnchantments(ItemStack item, Map<String, Integer> enchantments) {
        if (enchantments == null) {
            return item;
        }
        for (Map.Entry<String, Integer> entry : enchantments.entrySet()) {
            Integer level = entry.getValue();
            if (level == null || level <= 0) {
                continue;
            }
            if (entry.getKey().equalsIgnoreCase("RANDOM")) {
                item = item.enchantWithLevels(level, true, ThreadLocalRandom.current());
                continue;
            }
            Enchantment enchantment = enchantment(entry.getKey());
            if (enchantment == null) {
                plugin.getLogger().warning("Unknown enchantment in loot table: " + entry.getKey());
                continue;
            }
            if (item.getType() == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof EnchantmentStorageMeta bookMeta) {
                bookMeta.addStoredEnchant(enchantment, level, true);
                item.setItemMeta(bookMeta);
            } else {
                item.addUnsafeEnchantment(enchantment, level);
            }
        }
        return item;
    }

    private Rarity chooseRarity(Player player, Bait bait, int lure) {
        List<Rarity> rarities = rarityManager.getRarities(player);
        if (rarities.isEmpty()) {
            return null;
        }
        double total = 0;
        List<Double> weights = new ArrayList<>();
        for (Rarity rarity : rarities) {
            double weight = Math.max(0.01, rarity.chance() + rarity.lureChance() * lure);
            if (bait != null && bait.getTarget().contains(rarity)) {
                weight += bait.getChanceBonus();
            }
            weights.add(weight);
            total += weight;
        }
        double roll = ThreadLocalRandom.current().nextDouble(total);
        for (int index = 0; index < rarities.size(); index++) {
            roll -= weights.get(index);
            if (roll <= 0) {
                return rarities.get(index);
            }
        }
        return rarities.get(rarities.size() - 1);
    }

    static final class LootTable {
        @SerializedName("Type")
        String type;
        @SerializedName("Loot")
        List<LootDefinition> loot;
    }

    static final class LootDefinition {
        @SerializedName("Command")
        String command;
        @SerializedName("xp")
        int xp;
        @SerializedName("Type")
        String type;
        @SerializedName("Name")
        String name;
        @SerializedName("Lore")
        List<String> lore;
        @SerializedName("Enchantments")
        Map<String, Integer> enchantments;
        @SerializedName("Burned Type")
        String burnedType;
        @SerializedName("Chance")
        double chance = 100;
        @SerializedName("Min")
        int min = 1;
        @SerializedName("Max")
        int max = 1;
        @SerializedName("Wielded Enchantment Chance Overrides")
        Map<String, Double> enchantmentChanceOverrides;
        @SerializedName("Damage Min")
        Integer damageMin;
        @SerializedName("Damage Max")
        Integer damageMax;
        @SerializedName("Looting")
        boolean allowLooting = true;
        @SerializedName("Looting Chance Increase")
        Double lootingChanceIncrease;
        @SerializedName("Only Drop For")
        List<EntityType> onlyDropFor;
        @SerializedName("Child Loot Drop Count Min")
        Integer childLootDropCountMin;
        @SerializedName("Child Loot Drop Count Max")
        Integer childLootDropCountMax;
        @SerializedName("Child Loot")
        List<LootDefinition> childLoot;
        boolean requireCharged;
    }
}

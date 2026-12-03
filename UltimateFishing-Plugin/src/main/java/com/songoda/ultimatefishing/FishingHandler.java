package com.songoda.ultimatefishing;

import com.songoda.core.compatibility.folia.SchedulerUtils;
import com.songoda.core.text.AdventureUtils;
import com.songoda.core.text.MiniMessagePlaceholder;
import com.songoda.core.text.lang.Lang;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.lootables.Drop;
import com.songoda.ultimatefishing.api.lootables.LootablesManager;
import com.songoda.ultimatefishing.api.rarity.Rarity;
import com.songoda.ultimatefishing.api.rarity.RarityManager;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import com.songoda.ultimatefishing.tasks.BaitParticleTask;
import com.songoda.ultimatefishing.util.FoliaScheduler;
import net.vortexdevelopment.vinject.annotation.Inject;
import net.vortexdevelopment.vinject.annotation.component.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Component
public final class FishingHandler {
    private final Map<UUID, Long> criticalCooldown = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> inCritical = new ConcurrentHashMap<>();
    private final Map<UUID, AfkState> afkStates = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> castSlots = new ConcurrentHashMap<>();
    @Inject
    private RarityManager rarityManager;
    @Inject
    private BaitManager baitManager;
    @Inject
    private LootablesManager lootablesManager;
    @Inject
    private TournamentManager tournamentManager;
    @Inject
    private BaitParticleTask baitParticleTask;
    @Inject
    private UltimateFishingConfig settings;
    @Inject
    private UltimateFishing plugin;

    private void consumeBait(Player player, Bait bait, int slot) {
        ItemStack currentRod = slot < 0 ? player.getInventory().getItemInOffHand() : player.getInventory().getItem(slot);
        if (currentRod == null || currentRod.getType() != Material.FISHING_ROD) {
            return;
        }
        Bait currentBait = baitManager.getBait(currentRod);
        if (currentBait == null || !currentBait.getBait().equalsIgnoreCase(bait.getBait())) {
            return;
        }
        ItemStack updatedRod = bait.use(currentRod);
        if (slot < 0) {
            player.getInventory().setItemInOffHand(updatedRod);
        } else {
            player.getInventory().setItem(slot, updatedRod);
        }
    }

    private static Vector vector(Location owner, Entity entity) {
        Vector delta = owner.toVector().subtract(entity.getLocation().toVector());
        return new Vector(delta.getX() * .1, delta.getY() * .1 + Math.sqrt(Math.sqrt(delta.lengthSquared())) * .08, delta.getZ() * .1);
    }

    private static EquipmentSlot fishingHand(PlayerFishEvent event, Player player) {
        try {
            Object hand = event.getClass().getMethod("getHand").invoke(event);
            if (hand instanceof EquipmentSlot slot) {
                return slot;
            }
        } catch (ReflectiveOperationException ignored) {
            // PlayerFishEvent did not expose the hand on older Bukkit/Paper APIs.
        }

        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        boolean mainHandHasRod = mainHand != null && mainHand.getType() == Material.FISHING_ROD;
        boolean offHandHasRod = offHand != null && offHand.getType() == Material.FISHING_ROD;
        return offHandHasRod && !mainHandHasRod ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
    }

    public void processFishingEvent(PlayerFishEvent event) {
        Player player = event.getPlayer();
        if (event.getState() == PlayerFishEvent.State.FISHING) {
            int slot = fishingHand(event, player) == EquipmentSlot.OFF_HAND ? -1 : player.getInventory().getHeldItemSlot();
            castSlots.put(player.getUniqueId(), slot);
        }
        int rodSlot = castSlots.getOrDefault(player.getUniqueId(), player.getInventory().getHeldItemSlot());
        ItemStack rod = rodSlot < 0 ? player.getInventory().getItemInOffHand() : player.getInventory().getItem(rodSlot);
        if (rod == null || rod.getType() != Material.FISHING_ROD) {
            inCritical.remove(player.getUniqueId());
            return;
        }
        if (!player.hasPermission("ultimatefishing.use")) {
            return;
        }
        Bait bait = baitManager.getBait(rod);
        switch (event.getState()) {
            case CAUGHT_FISH -> catchFish(event, player, rod, bait, rodSlot);
            case FISHING -> startCast(event, player, rod, bait);
            case BITE -> {
                if (settings.isBellOnBite())
                    player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BELL, 1f, .1f);
            }
            case FAILED_ATTEMPT, REEL_IN -> {
                if (settings.isCriticalCastExpire()) inCritical.remove(player.getUniqueId());
            }
            default -> {
            }
        }
    }

    private void catchFish(PlayerFishEvent event, Player player, ItemStack rod, Bait bait, int rodSlot) {
        Entity caught = event.getCaught();
        if (caught == null) return;
        boolean removeCaught = !settings.isNoBaitNoRarity() || bait != null;
        EntityType afkChallengeMob = handleAfkChallenge(player);
        if (settings.isNoBaitNoRarity() && bait == null) {
            if (afkChallengeMob != null) {
                scheduleCaughtEntityWork(caught, player.getLocation().clone(), false, List.of(), afkChallengeMob);
            }
            return;
        }
        if (bait != null) {
            SchedulerUtils.runEntityTaskLater(plugin, player, () -> consumeBait(player, bait, rodSlot), 1L);
        }
        List<Drop> drops = new ArrayList<>(lootablesManager.getDrops(player, rod, bait));
        if (Boolean.TRUE.equals(inCritical.remove(player.getUniqueId()))) {
            for (int i = 1; i < settings.getCriticalDropMultiplier(); i++)
                drops.addAll(lootablesManager.getDrops(player, rod, bait));
        }
        List<ItemStack> itemDrops = new ArrayList<>();
        for (Drop drop : drops) {
            if (drop.itemStack() != null) {
                itemDrops.add(drop.itemStack().clone());
                Rarity rarity = rarityManager.getRarity(drop.itemStack());
                if (rarity != null && rarity.broadcast()) {
                    String playerName = player.getName();
                    FoliaScheduler.runGlobal(plugin, () -> {
                        for (Player online : Bukkit.getOnlinePlayers()) {
                            FoliaScheduler.runForEntity(plugin, online, () -> AdventureUtils.sendMessage(
                                    Lang.getComponent("Events.Catch Broadcast", new MiniMessagePlaceholder("username", playerName),
                                            new MiniMessagePlaceholder("rarity", rarity.rarity())), online), () -> {
                            });
                        }
                    });
                }
                if (rarity != null) tournamentManager.recordCatch(player, rarity);
            } else if (drop.command() != null) {
                String command = drop.command().replace("%player%", player.getName());
                FoliaScheduler.runGlobal(plugin, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
            } else if (drop.xp() > 0) {
                player.giveExp(drop.xp());
            }
        }
        if (removeCaught || afkChallengeMob != null || !itemDrops.isEmpty()) {
            scheduleCaughtEntityWork(caught, player.getLocation().clone(), removeCaught, itemDrops, afkChallengeMob);
        }
    }

    private void scheduleCaughtEntityWork(Entity caught, Location playerLocation, boolean removeCaught,
                                          List<ItemStack> itemDrops, EntityType afkChallengeMob) {
        Runnable action = () -> {
            Location caughtLocation = caught.getLocation().clone();
            if (removeCaught) {
                caught.remove();
            }
            dropAndSpawn(caughtLocation, playerLocation, itemDrops, afkChallengeMob);
        };
        if (SchedulerUtils.isOwnedByCurrentRegion(caught)) {
            action.run();
        } else {
            FoliaScheduler.runForEntity(plugin, caught, action, () -> FoliaScheduler.runAtLocation(plugin, playerLocation,
                    () -> dropAndSpawn(playerLocation.clone(), playerLocation, itemDrops, afkChallengeMob)));
        }
    }

    private void dropAndSpawn(Location dropLocation, Location playerLocation, List<ItemStack> itemDrops,
                              EntityType afkChallengeMob) {
        for (ItemStack itemStack : itemDrops) {
            Item item = dropLocation.getWorld().dropItem(dropLocation, itemStack);
            item.setVelocity(vector(playerLocation, item));
        }
        if (afkChallengeMob != null) {
            Entity mob = dropLocation.getWorld().spawnEntity(dropLocation, afkChallengeMob);
            mob.setVelocity(vector(playerLocation, mob));
        }
    }

    private EntityType handleAfkChallenge(Player player) {
        if (!settings.isAfkChallenges()) return null;
        UUID uuid = player.getUniqueId();
        AfkState state = afkStates.get(uuid);
        if (state == null) {
            afkStates.putIfAbsent(uuid, new AfkState(player.getLocation()));
            return null;
        }
        if (!state.sameLocation(player.getLocation())) {
            state.location = player.getLocation().clone();
            state.amount = 1;
            return null;
        }
        if (++state.amount < settings.getAfkTrigger()) {
            return null;
        }
        List<String> configured = settings.getAfkMobs();
        if (configured.isEmpty()) {
            return null;
        }
        try {
            EntityType mob = EntityType.valueOf(configured.get(ThreadLocalRandom.current().nextInt(configured.size())).toUpperCase());
            state.amount = 0;
            state.location = player.getLocation().clone();
            return mob;
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Invalid AFK challenge mob: " + exception.getMessage());
            return null;
        }
    }

    private void startCast(PlayerFishEvent event, Player player, ItemStack rod, Bait bait) {
        if (bait != null) baitParticleTask.addBait(bait, event.getHook());
        double chance = bait == null ? settings.getCriticalChance() : bait.getCriticalChance();
        if (Math.random() * 100 < chance && System.currentTimeMillis() >= criticalCooldown.getOrDefault(player.getUniqueId(), 0L)) {
            criticalCooldown.put(player.getUniqueId(), System.currentTimeMillis() + settings.getCriticalCooldown() * 1000L);
            inCritical.put(player.getUniqueId(), true);
            Lang.sendPrefixed(player, "Events.Critical");
            player.playSound(player.getLocation(), org.bukkit.Sound.ITEM_ARMOR_EQUIP_CHAIN, 1f, .1f);
        }
    }

    public void playerLeft(UUID playerId) {
        criticalCooldown.remove(playerId);
        inCritical.remove(playerId);
        afkStates.remove(playerId);
        castSlots.remove(playerId);
    }

    private static final class AfkState {
        private Location location;
        private int amount = 1;

        private AfkState(Location location) {
            this.location = location.clone();
        }

        private boolean sameLocation(Location other) {
            return location.getWorld() == other.getWorld() && location.getX() == other.getX()
                    && location.getY() == other.getY() && location.getZ() == other.getZ();
        }
    }
}

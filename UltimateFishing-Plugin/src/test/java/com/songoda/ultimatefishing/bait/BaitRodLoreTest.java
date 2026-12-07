package com.songoda.ultimatefishing.bait;

import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.config.UltimateFishingConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BaitRodLoreTest {
    private static final Component CUSTOM = Component.text("Family heirloom").clickEvent(ClickEvent.suggestCommand("/home"));
    private static final Component CUSTOM_SECOND = Component.text("Do not sell");

    @Test
    void depletionAndRebaitingKeepCustomizedLore() throws ReflectiveOperationException {
        BaitImpl bait = bait(1);
        TestRod rod = new TestRod(List.of(CUSTOM, CUSTOM_SECOND));
        TestRod baited = (TestRod) bait.applyBait(rod);
        assertEquals(3, baited.lore.size());
        assertEquals(List.of(CUSTOM, CUSTOM_SECOND), rod.lore);

        bait.use(baited);
        assertEquals(List.of(CUSTOM, CUSTOM_SECOND), baited.lore);
        assertEquals("UNSET", baited.tags.get(key("bait")));
        assertFalse(baited.tags.containsKey(key("bait_lore")));

        TestRod rebaited = (TestRod) bait.applyBait(baited);
        assertEquals(List.of(CUSTOM, CUSTOM_SECOND), rebaited.lore.subList(1, rebaited.lore.size()));
        assertEquals(1, rebaited.tags.get(key("max")));
    }

    @Test
    void useAndTopUpDoNotOverwriteCustomLoreWhenTheMarkerWasRemoved() throws ReflectiveOperationException {
        BaitImpl bait = bait(2);
        TestRod baited = (TestRod) bait.applyBait(new TestRod(List.of(CUSTOM)));
        baited.lore = List.of(CUSTOM, CUSTOM_SECOND);
        bait.use(baited);
        assertEquals(List.of(CUSTOM, CUSTOM_SECOND), baited.lore.subList(1, baited.lore.size()));
        assertEquals(1, baited.tags.get(key("uses")));

        baited.lore = List.of(CUSTOM, CUSTOM_SECOND);
        TestRod toppedUp = (TestRod) bait.applyBait(baited);
        assertEquals(List.of(CUSTOM, CUSTOM_SECOND), toppedUp.lore.subList(1, toppedUp.lore.size()));
        assertEquals(4, toppedUp.tags.get(key("max")));

        baited.lore = List.of(CUSTOM, CUSTOM_SECOND);
        bait.use(baited);
        assertEquals(List.of(CUSTOM, CUSTOM_SECOND), baited.lore);
    }

    @Test
    void olderSnapshotRodReplacesOnlyTheExactPreviouslyRenderedLine() throws ReflectiveOperationException {
        BaitImpl bait = bait(2);
        TestRod baited = (TestRod) bait.applyBait(new TestRod(List.of(CUSTOM)));
        Component oldBaitLore = baited.lore.get(0);
        baited.tags.remove(key("bait_lore"));
        baited.lore = List.of(CUSTOM, oldBaitLore);

        TestRod toppedUp = (TestRod) bait.applyBait(baited);
        assertEquals(List.of(CUSTOM), toppedUp.lore.subList(1, toppedUp.lore.size()));
    }

    private static BaitImpl bait(int uses) throws ReflectiveOperationException {
        BaitManager manager = (BaitManager) Proxy.newProxyInstance(BaitManager.class.getClassLoader(),
                new Class<?>[]{BaitManager.class}, (proxy, method, args) -> null);
        return new BaitImpl("Worm", "7", Material.STRING, 4, uses, List.of(), 0, false, 0,
                UltimateFishingConfig.class.getDeclaredConstructor().newInstance(), manager);
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey("ultimatefishing", name);
    }

    // Exercise the real apply/use methods without booting a Bukkit server.
    private static final class TestRod extends ItemStack {
        private List<Component> lore;
        private final Map<NamespacedKey, Object> tags = new HashMap<>();

        private TestRod(List<Component> lore) {
            super(Material.FISHING_ROD);
            this.lore = lore;
        }

        @Override
        public TestRod clone() {
            TestRod clone = new TestRod(lore);
            clone.tags.putAll(tags);
            return clone;
        }

        @Override
        public byte[] serializeAsBytes() {
            return new byte[0];
        }

        @Override
        public ItemMeta getItemMeta() {
            PersistentDataContainer container = (PersistentDataContainer) Proxy.newProxyInstance(
                    PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "get" -> tags.get(args[0]);
                        case "set" -> tags.put((NamespacedKey) args[0], args[2]);
                        case "remove" -> tags.remove(args[0]);
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
            return (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(), new Class<?>[]{ItemMeta.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "lore" -> {
                            if (args == null) {
                                yield lore;
                            }
                            @SuppressWarnings("unchecked")
                            List<Component> updated = (List<Component>) args[0];
                            lore = updated == null ? List.of() : List.copyOf(updated);
                            yield null;
                        }
                        case "hasLore" -> !lore.isEmpty();
                        case "getLore" -> lore.stream().map(Component::toString).toList();
                        case "hasDisplayName", "hasEnchants" -> false;
                        case "getPersistentDataContainer" -> container;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        @Override
        public boolean setItemMeta(ItemMeta meta) {
            return true;
        }
    }
}

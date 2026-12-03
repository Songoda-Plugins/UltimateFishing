package com.songoda.ultimatefishing.commands;

import com.songoda.core.command.CommandManager;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;
import com.songoda.ultimatefishing.api.tournament.TournamentManager;
import com.songoda.ultimatefishing.config.TournamentConfig;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UltimateFishingCompletionTest {
    private static final Command COMMAND = new Command("uf") {
        @Override
        public boolean execute(CommandSender sender, String label, String[] args) {
            return false;
        }
    };
    private TabCompleter completer;
    private BaitManager baits;
    private Bait bait;
    private TournamentConfig config;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        UltimateFishingCommand command = new UltimateFishingCommand();
        config = TournamentConfig.class.getDeclaredConstructor().newInstance();
        bait = (Bait) Proxy.newProxyInstance(Bait.class.getClassLoader(), new Class<?>[]{Bait.class}, (proxy, method, args) -> "Super Worms");
        baits = (BaitManager) Proxy.newProxyInstance(BaitManager.class.getClassLoader(), new Class<?>[]{BaitManager.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBaits" -> List.of(bait);
                    case "getBait" -> "Super Worms".equalsIgnoreCase((String) args[0]) ? bait : null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        TournamentManager tournaments = (TournamentManager) Proxy.newProxyInstance(TournamentManager.class.getClassLoader(), new Class<?>[]{TournamentManager.class},
                (proxy, method, args) -> List.of("Alice", "Bob"));
        set(command, "baitManager", baits);
        set(command, "tournamentManager", tournaments);
        set(command, "tournamentConfig", config);

        CommandManager manager = new CommandManager();
        manager.init(null);
        set(manager, "commandInstances", Map.of("uf", command));
        Field field = CommandManager.class.getDeclaredField("sharedTabCompleter");
        field.setAccessible(true);
        completer = (TabCompleter) field.get(manager);
    }

    @Test
    void usesCommandPermissionsAndSenderTypeForRootSuggestions() {
        Set<String> permissions = Set.of("ultimatefishing.sell", "ultimatefishing.give", "ultimatefishing.admin");
        assertEquals(List.of("give", "reload"), complete(sender(CommandSender.class, permissions), ""));
        assertTrue(complete(sender(Player.class, permissions), "").containsAll(List.of("sell", "settings", "give", "reload")));
        assertFalse(complete(sender(Player.class, permissions), "").contains("baitshop"));
    }

    @Test
    void completesGiveArgumentsAndResolvesTheSuggestedBaitToken() {
        CommandSender admin = sender(CommandSender.class, Set.of("ultimatefishing.give"));
        assertEquals(List.of("Alice"), complete(admin, "give", "a"));
        assertEquals(List.of("Super_Worms"), complete(admin, "give", "Alice", "super_"));
        assertEquals(List.of("2"), complete(admin, "give", "Alice", "Super_Worms", "2"));
        assertEquals(List.of(), complete(admin, "give", "Alice", "Super_Worms", "2", ""));
        BaitResolver resolver = new BaitResolver(baits);
        assertSame(bait, resolver.resolve("Super_Worms").bait());
        assertNull(resolver.resolve("Missing").bait());
        assertEquals(List.of(), complete(sender(CommandSender.class, Set.of()), "give", "Alice", ""));
    }

    @Test
    void resolvesUnquotedNamesBeforeParsingTheOptionalAmount() {
        BaitResolver resolver = new BaitResolver(baits);
        assertEquals(new BaitResolver.Selection("Super Worms", bait, "3"), resolver.resolve("Super Worms 3"));
        assertEquals(new BaitResolver.Selection("Super Worms", bait, "1"), resolver.resolve("Super Worms"));
        assertEquals(new BaitResolver.Selection("Super_Worms", bait, "invalid"), resolver.resolve("Super_Worms invalid"));
        assertNull(resolver.resolve("Missing Worms 3").bait());
    }

    @Test
    void completesIndividualWordsAndOnlyOffersAmountsAfterKnownBait() {
        CommandSender admin = sender(CommandSender.class, Set.of("ultimatefishing.give"));
        assertEquals(List.of("Worms"), complete(admin, "give", "Alice", "Super", "W"));
        assertEquals(List.of("1", "2", "3"), complete(admin, "give", "Alice", "Super", "Worms", ""));
        assertEquals(List.of(), complete(admin, "give", "Alice", "Unknown", ""));
    }

    @Test
    void completesTournamentDurationAfterMultiWordName() throws ReflectiveOperationException {
        CommandSender host = sender(CommandSender.class, Set.of("ultimatefishing.tournament.start"));
        assertEquals(List.of("start"), complete(host, "tournament", ""));
        assertEquals(List.of("30m"), complete(host, "tournament", "start", "Weekend", "Finals", "30m"));
        assertEquals(List.of(), complete(sender(CommandSender.class, Set.of("ultimatefishing.tournament")), "tournament", "start", ""));
        set(config, "enabled", false);
        assertEquals(List.of(), complete(host, "tournament", ""));
    }

    @Test
    void completesResetPlayersOnlyWithTheCorrectPermission() {
        assertEquals(List.of("Bob"), complete(sender(CommandSender.class, Set.of("ultimatefishing.resetplayer")), "resetplayer", "b"));
        assertEquals(List.of(), complete(sender(CommandSender.class, Set.of()), "resetplayer", "b"));
    }

    private List<String> complete(CommandSender sender, String... args) {
        return completer.onTabComplete(sender, COMMAND, "ultimatefishing", args);
    }

    private static CommandSender sender(Class<?> type, Set<String> permissions) {
        return (CommandSender) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getName().equals("hasPermission")) {
                return permissions.contains(args[0]);
            }
            throw new UnsupportedOperationException(method.getName());
        });
    }

    private static void set(Object target, String name, Object value) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}

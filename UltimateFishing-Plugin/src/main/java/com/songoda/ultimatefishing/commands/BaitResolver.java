package com.songoda.ultimatefishing.commands;

import com.songoda.core.command.ParameterResolver;
import com.songoda.core.command.annotation.Resolver;
import com.songoda.ultimatefishing.api.bait.Bait;
import com.songoda.ultimatefishing.api.bait.BaitManager;

import java.util.Set;

@Resolver
public final class BaitResolver implements ParameterResolver<BaitResolver.Selection> {
    private final BaitManager baits;

    public BaitResolver(BaitManager baits) {
        this.baits = baits;
    }

    @Override
    public Selection resolve(String input) {
        Bait whole = find(baits, input);
        if (whole != null) return new Selection(input, whole, "1");
        int split = input.lastIndexOf(' ');
        if (split > 0) {
            String name = input.substring(0, split);
            Bait bait = find(baits, name);
            if (bait != null) return new Selection(name, bait, input.substring(split + 1));
        }
        return new Selection(input, null, "1");
    }

    static Bait find(BaitManager baits, String name) {
        Bait exact = baits.getBait(name);
        if (exact != null || !name.contains("_")) return exact;
        Bait match = null;
        for (Bait bait : baits.getBaits()) {
            if (token(bait.getBait()).equalsIgnoreCase(name)) {
                if (match != null) return null;
                match = bait;
            }
        }
        return match;
    }

    @Override
    public boolean supports(Class<?> type) {
        return type == Selection.class;
    }

    @Override
    public Set<Class<?>> getSupportedTypes() {
        return Set.of(Selection.class);
    }

    static String token(String name) {
        return name.replace(' ', '_');
    }

    public record Selection(String input, Bait bait, String amount) {
    }
}

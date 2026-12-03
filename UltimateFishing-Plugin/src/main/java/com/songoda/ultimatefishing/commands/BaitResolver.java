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
        return new Selection(input, baits.getBait(input.replace('_', ' ')));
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

    public record Selection(String input, Bait bait) {
    }
}

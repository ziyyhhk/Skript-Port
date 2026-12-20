package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** The Brigadier world argument Paper normally provides (world name or UUID). */
public final class SkriptPortWorldArgument implements ArgumentType<World> {

    @Override
    public World parse(StringReader reader) throws CommandSyntaxException {
        String token = reader.readString();
        World world = Bukkit.getWorld(token);
        if (world == null) {
            try {
                world = Bukkit.getWorld(UUID.fromString(token));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (world == null) {
            for (World candidate : Bukkit.getWorlds()) {
                if (candidate.getName().equalsIgnoreCase(token)) {
                    world = candidate;
                    break;
                }
            }
        }
        if (world == null) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().create(token);
        }
        return world;
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (World world : Bukkit.getWorlds()) {
            if (world.getName().toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(world.getName());
            }
        }
        return CompletableFuture.completedFuture(builder.build());
    }
}

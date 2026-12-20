package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.bukkit.GameMode;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/** The Brigadier gamemode argument Paper normally provides ({@code survival}, {@code creative}, also {@code s/c/a/sp} and {@code 0-3}). */
public final class SkriptPortGameModeArgument implements CustomArgumentType<GameMode, String> {

    @Override
    public GameMode parse(StringReader reader) throws CommandSyntaxException {
        String token = reader.readUnquotedString();
        GameMode mode = byName(token);
        if (mode == null) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().create(token);
        }
        return mode;
    }

    @Override
    public ArgumentType<String> getNativeType() {
        return StringArgumentType.word();
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (GameMode mode : GameMode.values()) {
            String name = mode.name().toLowerCase(Locale.ROOT);
            if (name.startsWith(remaining)) {
                builder.suggest(name);
            }
        }
        return CompletableFuture.completedFuture(builder.build());
    }

    private static GameMode byName(String token) {
        switch (token.toLowerCase(Locale.ROOT)) {
            case "survival":
            case "s":
            case "0":
                return GameMode.SURVIVAL;
            case "creative":
            case "c":
            case "1":
                return GameMode.CREATIVE;
            case "adventure":
            case "a":
            case "2":
                return GameMode.ADVENTURE;
            case "spectator":
            case "sp":
            case "3":
                return GameMode.SPECTATOR;
            default:
                return null;
        }
    }
}

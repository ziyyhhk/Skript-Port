package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The Brigadier player argument Paper normally provides. Cardboard has no
 * VanillaArgumentProvider, so Paper's version throws; this parses a player
 * name or simple selector (@a/@p/@r/@s/@e) and resolves it via Bukkit.
 */
public final class SkriptPortPlayerArgument implements CustomArgumentType<PlayerSelectorArgumentResolver, String> {

    @Override
    public PlayerSelectorArgumentResolver parse(StringReader reader) throws CommandSyntaxException {
        String token = SkriptPortSelectors.readToken(reader);
        if (token.isEmpty()) {
            throw SkriptPortSelectors.notFound(token);
        }
        return source -> resolvePlayers(token, source);
    }

    @Override
    public ArgumentType<String> getNativeType() {
        // The client only needs a known Brigadier type; parsing stays server-side.
        return StringArgumentType.word();
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String selector : new String[]{"@a", "@p", "@r", "@s", "@e"}) {
            if (selector.startsWith(remaining)) {
                builder.suggest(selector);
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(player.getName());
            }
        }
        return CompletableFuture.completedFuture(builder.build());
    }

    private static List<Player> resolvePlayers(String token, CommandSourceStack source) throws CommandSyntaxException {
        if (token.startsWith("@") && token.length() >= 2) {
            char selector = token.charAt(1);
            Map<String, String> args = SkriptPortSelectors.parseArgs(token);
            List<Entity> base;
            switch (selector) {
                case 'a':
                    base = new ArrayList<>(Bukkit.getOnlinePlayers());
                    break;
                case 'p':
                    base = new ArrayList<>(Bukkit.getOnlinePlayers());
                    args.putIfAbsent("sort", "nearest");
                    args.putIfAbsent("limit", "1");
                    break;
                case 'r':
                    base = new ArrayList<>(Bukkit.getOnlinePlayers());
                    args.putIfAbsent("sort", "random");
                    args.putIfAbsent("limit", "1");
                    break;
                case 's':
                    if (source.getExecutor() instanceof Player player) {
                        base = new ArrayList<>(List.of(player));
                    } else {
                        throw SkriptPortSelectors.notFound(token);
                    }
                    break;
                case 'e':
                    base = new ArrayList<>(Bukkit.getOnlinePlayers());
                    break;
                default:
                    throw SkriptPortSelectors.notFound(token);
            }
            List<Player> players = new ArrayList<>();
            for (Entity entity : SkriptPortSelectors.applyFilters(base, args, source.getLocation())) {
                if (entity instanceof Player player) {
                    players.add(player);
                }
            }
            if (players.isEmpty()) {
                throw SkriptPortSelectors.notFound(token);
            }
            return players;
        }
        Player player = SkriptPortSelectors.findPlayer(token);
        if (player == null) {
            throw SkriptPortSelectors.notFound(token);
        }
        return List.of(player);
    }
}

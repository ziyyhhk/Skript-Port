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
import io.papermc.paper.command.brigadier.argument.resolvers.selector.EntitySelectorArgumentResolver;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The Brigadier entity argument Paper normally provides, backed by Bukkit
 * lookups (player name, UUID, or a simple @a/@p/@r/@s/@e selector).
 */
public final class SkriptPortEntityArgument implements CustomArgumentType<EntitySelectorArgumentResolver, String> {

    @Override
    public EntitySelectorArgumentResolver parse(StringReader reader) throws CommandSyntaxException {
        String token = SkriptPortSelectors.readToken(reader);
        if (token.isEmpty()) {
            throw SkriptPortSelectors.notFound(token);
        }
        return source -> resolveEntities(token, source);
    }

    @Override
    public ArgumentType<String> getNativeType() {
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

    private static List<Entity> resolveEntities(String token, CommandSourceStack source) throws CommandSyntaxException {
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
                    base = allEntities();
                    args.putIfAbsent("sort", "random");
                    args.putIfAbsent("limit", "1");
                    break;
                case 's':
                    if (source.getExecutor() != null) {
                        base = new ArrayList<>(List.of(source.getExecutor()));
                    } else {
                        throw SkriptPortSelectors.notFound(token);
                    }
                    break;
                case 'e':
                    base = allEntities();
                    break;
                default:
                    throw SkriptPortSelectors.notFound(token);
            }
            List<Entity> entities = SkriptPortSelectors.applyFilters(base, args, source.getLocation());
            if (entities.isEmpty()) {
                throw SkriptPortSelectors.notFound(token);
            }
            return entities;
        }
        try {
            Entity byUuid = Bukkit.getEntity(UUID.fromString(token));
            if (byUuid != null) {
                return List.of(byUuid);
            }
        } catch (IllegalArgumentException ignored) {
        }
        Player player = SkriptPortSelectors.findPlayer(token);
        if (player != null) {
            return List.of(player);
        }
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getName().equalsIgnoreCase(token)) {
                    return List.of(entity);
                }
            }
        }
        throw SkriptPortSelectors.notFound(token);
    }

    private static List<Entity> allEntities() {
        List<Entity> entities = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            entities.addAll(world.getEntities());
        }
        return entities;
    }
}

package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Shared token/selector handling for the player and entity Brigadier arguments. */
final class SkriptPortSelectors {

    private SkriptPortSelectors() {
    }

    static CommandSyntaxException notFound(String input) {
        return CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().create(input);
    }

    /** Reads one space-separated token (player names, UUIDs, @selectors with [args]). */
    static String readToken(StringReader reader) {
        int start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    static Player findPlayer(String token) {
        Player exact = Bukkit.getPlayerExact(token);
        if (exact != null) {
            return exact;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().equalsIgnoreCase(token)) {
                return player;
            }
        }
        return null;
    }

    /** Parses {@code @a[type=player,limit=1]} style selector arguments. */
    static Map<String, String> parseArgs(String token) {
        Map<String, String> args = new LinkedHashMap<>();
        int left = token.indexOf('[');
        int right = token.lastIndexOf(']');
        if (left < 0 || right <= left) {
            return args;
        }
        for (String part : token.substring(left + 1, right).split(",")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                args.put(part.substring(0, eq).trim().toLowerCase(Locale.ROOT), part.substring(eq + 1).trim());
            }
        }
        return args;
    }

    static List<Entity> applyFilters(List<Entity> input, Map<String, String> args, Location from) {
        List<Entity> result = new ArrayList<>(input);

        String type = args.get("type");
        if (type != null) {
            boolean negated = type.startsWith("!");
            String wanted = stripBang(type);
            result.removeIf(entity -> matchesType(entity, wanted) == negated);
        }

        String name = args.get("name");
        if (name != null) {
            boolean negated = name.startsWith("!");
            String wanted = stripBang(name).replace("\"", "");
            result.removeIf(entity -> entity.getName().equalsIgnoreCase(wanted) == negated);
        }

        String gamemode = args.get("gamemode");
        if (gamemode != null) {
            boolean negated = gamemode.startsWith("!");
            String wanted = stripBang(gamemode);
            result.removeIf(entity -> {
                boolean matches = entity instanceof Player player
                        && player.getGameMode().name().equalsIgnoreCase(wanted);
                return matches == negated;
            });
        }

        String distance = args.get("distance");
        if (distance != null && from != null) {
            double[] range = parseRange(distance);
            if (range != null) {
                result.removeIf(entity -> {
                    double d = Math.sqrt(distanceSquared(entity, from));
                    return d < range[0] || d > range[1];
                });
            }
        }

        String sort = args.get("sort");
        if (sort != null) {
            switch (sort.toLowerCase(Locale.ROOT)) {
                case "nearest":
                    if (from != null) {
                        result.sort(Comparator.comparingDouble(entity -> distanceSquared(entity, from)));
                    }
                    break;
                case "farthest":
                    if (from != null) {
                        result.sort(Comparator.comparingDouble((Entity entity) -> distanceSquared(entity, from)).reversed());
                    }
                    break;
                case "random":
                    Collections.shuffle(result, ThreadLocalRandom.current());
                    break;
                default:
                    break;
            }
        }

        String limit = args.get("limit");
        if (limit != null) {
            try {
                int max = Integer.parseInt(limit.replace("!", "").trim());
                if (max >= 0 && result.size() > max) {
                    result = new ArrayList<>(result.subList(0, max));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    private static String stripBang(String value) {
        return value.startsWith("!") ? value.substring(1) : value;
    }

    private static boolean matchesType(Entity entity, String wanted) {
        String w = wanted.toLowerCase(Locale.ROOT);
        int colon = w.indexOf(':');
        if (colon >= 0) {
            w = w.substring(colon + 1);
        }
        if (w.equals("player")) {
            return entity instanceof Player;
        }
        return entity.getType().name().equalsIgnoreCase(w)
                || entity.getType().getKey().getKey().equalsIgnoreCase(w);
    }

    private static double[] parseRange(String value) {
        try {
            int dots = value.indexOf("..");
            if (dots < 0) {
                return new double[]{0, Double.parseDouble(value)};
            }
            String lo = value.substring(0, dots);
            String hi = value.substring(dots + 2);
            double min = lo.isEmpty() ? 0 : Double.parseDouble(lo);
            double max = hi.isEmpty() ? Double.MAX_VALUE : Double.parseDouble(hi);
            return new double[]{min, max};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static double distanceSquared(Entity entity, Location from) {
        Location loc = entity.getLocation();
        if (loc.getWorld() == null || from.getWorld() == null || !loc.getWorld().equals(from.getWorld())) {
            return Double.POSITIVE_INFINITY;
        }
        double dx = loc.getX() - from.getX();
        double dy = loc.getY() - from.getY();
        double dz = loc.getZ() - from.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
}

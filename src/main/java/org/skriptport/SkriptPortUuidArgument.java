package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.UUID;

/** The Brigadier UUID argument Paper normally provides. */
public final class SkriptPortUuidArgument implements ArgumentType<UUID> {

    @Override
    public UUID parse(StringReader reader) throws CommandSyntaxException {
        String token = reader.readUnquotedString();
        try {
            return UUID.fromString(token);
        } catch (IllegalArgumentException e) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().create(token);
        }
    }
}

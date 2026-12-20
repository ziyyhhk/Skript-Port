package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;

import java.util.UUID;

/** The Brigadier UUID argument Paper normally provides. */
public final class SkriptPortUuidArgument implements CustomArgumentType<UUID, String> {

    @Override
    public UUID parse(StringReader reader) throws CommandSyntaxException {
        String token = reader.readUnquotedString();
        try {
            return UUID.fromString(token);
        } catch (IllegalArgumentException e) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().create(token);
        }
    }

    @Override
    public ArgumentType<String> getNativeType() {
        return StringArgumentType.word();
    }
}

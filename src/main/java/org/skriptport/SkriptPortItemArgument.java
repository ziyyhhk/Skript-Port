package org.skriptport;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

/**
 * The Brigadier item-stack argument Paper normally provides, backed by
 * Cardboard's own item parser ({@code ItemFactory#createItemStack}).
 */
public final class SkriptPortItemArgument implements CustomArgumentType<ItemStack, String> {

    @Override
    public ItemStack parse(StringReader reader) throws CommandSyntaxException {
        String input = reader.getRemaining();
        reader.setCursor(reader.getTotalLength());
        try {
            return Bukkit.getItemFactory().createItemStack(input);
        } catch (IllegalArgumentException e) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherParseException().create(input);
        }
    }

    @Override
    public ArgumentType<String> getNativeType() {
        return StringArgumentType.greedyString();
    }
}

package org.skriptport.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Paper wraps plugin commands in a mirror tree and sends the native argument
 * type to the client ({@code WrappedArgumentCommandNode}). Cardboard has no
 * such mirroring, so Skript's {@code ScriptArgumentType} reaches the command
 * packet serializer as-is and vanilla's exact-class lookup throws
 * "Unrecognized argument type", kicking the player on join. Unwrap every
 * {@link CustomArgumentType} to its native type before serialization.
 */
@Mixin(targets = "net.minecraft.commands.synchronization.ArgumentTypeInfos", remap = false)
public class ArgumentTypeInfosMixin {

    @SuppressWarnings("rawtypes")
    @ModifyVariable(method = "unpack", at = @At("HEAD"), argsOnly = true, remap = false)
    private static ArgumentType<?> skriptport$unwrapCustomArgumentType(ArgumentType<?> argumentType) {
        ArgumentType type = argumentType;
        while (type instanceof CustomArgumentType custom && custom.getNativeType() != type) {
            type = custom.getNativeType();
        }
        return type;
    }
}

package org.skriptport.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.inventory.ItemStack;
import org.skriptport.SkriptPortItemArgument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cardboard does not implement Paper's {@code VanillaArgumentProvider}, so
 * {@code ArgumentTypes.itemStack()} throws NoSuchElementException and aborts
 * Skript's enable. Supply the item-stack parser directly.
 */
@Mixin(value = ArgumentTypes.class, remap = false)
public class ArgumentTypesMixin {

    @Inject(method = "itemStack", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$itemStack(CallbackInfoReturnable<ArgumentType<ItemStack>> cir) {
        cir.setReturnValue(new SkriptPortItemArgument());
    }
}

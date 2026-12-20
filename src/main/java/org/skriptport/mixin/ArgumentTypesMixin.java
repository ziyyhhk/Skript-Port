package org.skriptport.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.EntitySelectorArgumentResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.skriptport.SkriptPortEntityArgument;
import org.skriptport.SkriptPortGameModeArgument;
import org.skriptport.SkriptPortItemArgument;
import org.skriptport.SkriptPortPlayerArgument;
import org.skriptport.SkriptPortUuidArgument;
import org.skriptport.SkriptPortWorldArgument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Cardboard does not implement Paper's {@code VanillaArgumentProvider}, so
 * {@code ArgumentTypes.*} factories throw NoSuchElementException and abort
 * Skript's enable. Supply the parsers Skript asks for directly.
 */
@Mixin(value = ArgumentTypes.class, remap = false)
public class ArgumentTypesMixin {

    @Inject(method = "itemStack", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$itemStack(CallbackInfoReturnable<ArgumentType<ItemStack>> cir) {
        cir.setReturnValue(new SkriptPortItemArgument());
    }

    @Inject(method = "player", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$player(CallbackInfoReturnable<ArgumentType<PlayerSelectorArgumentResolver>> cir) {
        cir.setReturnValue(new SkriptPortPlayerArgument());
    }

    @Inject(method = "players", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$players(CallbackInfoReturnable<ArgumentType<PlayerSelectorArgumentResolver>> cir) {
        cir.setReturnValue(new SkriptPortPlayerArgument());
    }

    @Inject(method = "entity", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$entity(CallbackInfoReturnable<ArgumentType<EntitySelectorArgumentResolver>> cir) {
        cir.setReturnValue(new SkriptPortEntityArgument());
    }

    @Inject(method = "entities", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$entities(CallbackInfoReturnable<ArgumentType<EntitySelectorArgumentResolver>> cir) {
        cir.setReturnValue(new SkriptPortEntityArgument());
    }

    @Inject(method = "gameMode", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$gameMode(CallbackInfoReturnable<ArgumentType<GameMode>> cir) {
        cir.setReturnValue(new SkriptPortGameModeArgument());
    }

    @Inject(method = "world", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$world(CallbackInfoReturnable<ArgumentType<World>> cir) {
        cir.setReturnValue(new SkriptPortWorldArgument());
    }

    @Inject(method = "uuid", at = @At("HEAD"), cancellable = true, remap = false)
    private static void skriptport$uuid(CallbackInfoReturnable<ArgumentType<UUID>> cir) {
        cir.setReturnValue(new SkriptPortUuidArgument());
    }
}

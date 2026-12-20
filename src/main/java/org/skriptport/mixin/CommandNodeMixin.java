package org.skriptport.mixin;

import com.mojang.brigadier.tree.CommandNode;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Locale;
import java.util.Map;

/**
 * Skript removes script command nodes from the Brigadier dispatcher when a
 * script is reloaded or unloaded. Vanilla Brigadier has no removal API, so add
 * one and also drop the matching Bukkit command-map entries; otherwise stale
 * entries block re-registration and keep the old command visible.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = CommandNode.class, remap = false)
public abstract class CommandNodeMixin {

    @Shadow
    @Final
    private Map children;

    @Shadow
    @Final
    private Map literals;

    @Shadow
    @Final
    private Map arguments;

    public void removeCommand(String name) {
        if (name == null) {
            return;
        }
        this.children.remove(name);
        this.literals.remove(name);
        this.arguments.remove(name);
        try {
            CommandMap commandMap = Bukkit.getCommandMap();
            if (commandMap == null) {
                return;
            }
            Map<String, org.bukkit.command.Command> knownCommands = commandMap.getKnownCommands();
            if (knownCommands == null) {
                return;
            }
            knownCommands.remove(name);
            knownCommands.remove(name.toLowerCase(Locale.ROOT));
        } catch (Throwable ignored) {
            // The Brigadier node is already gone; Bukkit cleanup is best-effort.
        }
    }
}

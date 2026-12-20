package org.skriptport.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Skript's ScriptCommandRegistrar reflects on the Paper Commands registrar it
 * receives during LifecycleEvents.COMMANDS and expects the CraftBukkit-only
 * setValid()/invalidate() lifecycle methods. Cardboard registers commands
 * immediately, so these are no-ops.
 */
@Mixin(targets = "org.cardboardpowered.impl.command.CardboardCommands", remap = false)
public abstract class CardboardCommandsMixin {

    public void setValid() {
    }

    public void invalidate() {
    }
}

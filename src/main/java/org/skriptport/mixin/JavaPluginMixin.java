package org.skriptport.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.bukkit.plugin.java.JavaPlugin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

/**
 * Cardboard loads plugins from the Skript/ folder, so Skript's raw data folder
 * would be Skript/Skript. Point Skript at the Skript/ folder itself: config.sk,
 * scripts/, lang/ and aliases/ then live next to the bundled engine jar.
 */
@Mixin(value = JavaPlugin.class, remap = false)
public abstract class JavaPluginMixin {

    @Shadow
    private File dataFolder;

    @Shadow
    private File configFile;

    @Inject(
            method = "init(Lorg/bukkit/Server;Lorg/bukkit/plugin/PluginDescriptionFile;Ljava/io/File;Ljava/io/File;Ljava/lang/ClassLoader;Lio/papermc/paper/plugin/configuration/PluginMeta;Ljava/util/logging/Logger;)V",
            at = @At("TAIL")
    )
    private void skriptport$useSkriptFolderAsDataFolder(CallbackInfo ci) {
        JavaPlugin self = (JavaPlugin) (Object) this;
        if (self.getDescription() != null && "Skript".equals(self.getDescription().getName())) {
            File folder = FabricLoader.getInstance().getGameDir().resolve("Skript").toFile();
            this.dataFolder = folder;
            this.configFile = new File(folder, "config.yml");
        }
    }
}

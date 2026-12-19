package org.skriptport;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Runs before Minecraft starts. Installs the bundled Skript plugin jar into the
 * plugins folder so Cardboard's plugin loader picks it up during server startup.
 */
public class SkriptPortPreLaunch implements PreLaunchEntrypoint {

    private static final String EMBEDDED_SKRIPT = "/skript/Skript-2.15.3.jar";
    private static final String SKRIPT_FILE_NAME = "Skript-2.15.3.jar";

    @Override
    public void onPreLaunch() {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        Path pluginsDir = gameDir.resolve("plugins");

        try {
            Files.createDirectories(pluginsDir);
            installSkript(pluginsDir);
            seedConfig(pluginsDir);
        } catch (Exception e) {
            throw new RuntimeException("Skript Port failed to install Skript into " + pluginsDir, e);
        }
    }

    private void installSkript(Path pluginsDir) throws Exception {
        Path target = pluginsDir.resolve(SKRIPT_FILE_NAME);
        if (Files.exists(target)) {
            // Never overwrite: the server owner may have updated or patched Skript.
            return;
        }

        try (InputStream in = SkriptPortPreLaunch.class.getResourceAsStream(EMBEDDED_SKRIPT)) {
            if (in == null) {
                throw new IllegalStateException("Embedded Skript jar missing from mod: " + EMBEDDED_SKRIPT);
            }
            Path tmp = pluginsDir.resolve(SKRIPT_FILE_NAME + ".tmp");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Skript refuses to enable on server platforms it does not recognize as
     * Paper/Spigot. Cardboard is one of those, so pre-seed the config with the
     * platform override on first run. An existing config is never touched.
     */
    private void seedConfig(Path pluginsDir) throws Exception {
        Path skriptDir = pluginsDir.resolve("Skript");
        Path config = skriptDir.resolve("config.sk");
        if (Files.exists(config)) {
            return;
        }
        Files.createDirectories(skriptDir);
        Files.writeString(config,
                "# Created by Skript Port\n" +
                "allow unsafe platforms: true\n");
    }
}

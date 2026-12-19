package org.skriptport;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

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
            logScripts(gameDir, pluginsDir);
        } catch (Exception e) {
            throw new RuntimeException("Skript Port failed to install Skript into " + pluginsDir, e);
        }
    }

    private void logScripts(Path gameDir, Path pluginsDir) throws IOException {
        Path scriptsDir = pluginsDir.resolve("Skript").resolve("scripts");
        System.out.println("[Skript Port] Server dir: " + gameDir.toAbsolutePath());
        System.out.println("[Skript Port] Skript scripts dir: " + scriptsDir.toAbsolutePath());
        if (!Files.isDirectory(scriptsDir)) {
            System.out.println("[Skript Port] scripts dir does not exist yet (Skript creates it on first enable)");
            return;
        }
        try (Stream<Path> stream = Files.walk(scriptsDir)) {
            List<Path> files = stream.filter(Files::isRegularFile).toList();
            if (files.isEmpty()) {
                System.out.println("[Skript Port] scripts dir is EMPTY - no files at all");
                return;
            }
            for (Path file : files) {
                String rel = scriptsDir.relativize(file).toString().replace('\\', '/');
                long size = Files.size(file);
                boolean loadable = rel.toLowerCase(Locale.ROOT).endsWith(".sk");
                System.out.println("[Skript Port] " + (loadable ? "LOADABLE" : "IGNORED by Skript") + ": " + rel + " (" + size + " bytes)");
                if (!loadable && rel.toLowerCase(Locale.ROOT).endsWith(".sk.txt")) {
                    System.out.println("[Skript Port]   ^ this is " + rel + " - Skript only loads *.sk, rename it (remove the .txt)!");
                }
            }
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

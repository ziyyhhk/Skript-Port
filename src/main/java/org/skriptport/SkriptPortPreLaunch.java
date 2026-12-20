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
 * plugins folder so Cardboard's plugin loader picks it up during server startup,
 * and makes sure scripts the owner uploaded are where Skript looks for them.
 */
public class SkriptPortPreLaunch implements PreLaunchEntrypoint {

    private static final String EMBEDDED_SKRIPT = "/skript/Skript-2.15.3.jar";
    private static final String SKRIPT_FILE_NAME = "Skript-2.15.3.jar";

    @Override
    public void onPreLaunch() {
        Path gameDir = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
        Path pluginsDir = gameDir.resolve("plugins");

        try {
            Files.createDirectories(pluginsDir);
            installSkript(pluginsDir);
            seedConfig(pluginsDir);
            installDefaultScript(pluginsDir);
            importStrayScripts(gameDir, pluginsDir);
            logScripts(gameDir, pluginsDir);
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
        System.out.println("[Skript Port] Installed " + SKRIPT_FILE_NAME + " into " + pluginsDir);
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

    /**
     * Installs a minimal, known-good drop-lock script on first run. It gives
     * the owner a guaranteed-correct reference for /sp-drop and an "on drop"
     * event test that does not depend on any custom script.
     */
    private void installDefaultScript(Path pluginsDir) throws Exception {
        Path scriptsDir = pluginsDir.resolve("Skript").resolve("scripts");
        Path file = scriptsDir.resolve("sp-drop-lock.sk");
        if (Files.exists(file)) {
            return;
        }
        Files.createDirectories(scriptsDir);
        Files.writeString(file,
                "# Installed by Skript Port\n" +
                "# /sp-drop toggles whether players can drop items\n" +
                "\n" +
                "command /sp-drop:\n" +
                "    trigger:\n" +
                "        if {sp::drop-locked} is true:\n" +
                "            set {sp::drop-locked} to false\n" +
                "            send \"&aDropping enabled\" to sender\n" +
                "        else:\n" +
                "            set {sp::drop-locked} to true\n" +
                "            send \"&cDropping disabled\" to sender\n" +
                "\n" +
                "on drop:\n" +
                "    if {sp::drop-locked} is true:\n" +
                "        cancel event\n");
    }

    /**
     * Finds script files that were uploaded somewhere else and puts them into
     * plugins/Skript/scripts, where Skript actually loads them from. Also
     * renames aa.sk.txt style files, which Skript silently ignores.
     */
    private void importStrayScripts(Path gameDir, Path pluginsDir) throws IOException {
        Path scriptsDir = pluginsDir.resolve("Skript").resolve("scripts");
        Path skriptDir = pluginsDir.resolve("Skript");
        Files.createDirectories(scriptsDir);

        // 1) Fix ".sk.txt" files already inside the scripts folder.
        try (Stream<Path> stream = Files.walk(scriptsDir)) {
            for (Path file : stream.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                if (name.toLowerCase(Locale.ROOT).endsWith(".sk.txt")) {
                    Path target = file.resolveSibling(name.substring(0, name.length() - 4));
                    if (Files.exists(target)) {
                        System.out.println("[Skript Port] Found " + file.getFileName() + " but " + target.getFileName() + " already exists - skipped");
                    } else {
                        Files.move(file, target);
                        System.out.println("[Skript Port] Renamed " + file.getFileName() + " -> " + target.getFileName());
                    }
                }
            }
        }

        // 2) Import stray script files from anywhere under the server dir.
        try (Stream<Path> stream = Files.walk(gameDir, 8)) {
            for (Path file : stream.filter(Files::isRegularFile).toList()) {
                if (file.startsWith(scriptsDir)) {
                    continue;
                }
                if (isInsideHeavyDir(gameDir, file)) {
                    continue;
                }
                // Never import Skript's own config.sk / config backups.
                if (file.getParent() != null && file.getParent().equals(skriptDir)) {
                    continue;
                }
                String name = file.getFileName().toString();
                String lower = name.toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".sk") && !lower.endsWith(".sk.txt")) {
                    continue;
                }
                if (lower.endsWith(".sk.txt")) {
                    name = name.substring(0, name.length() - 4);
                }
                Path target = scriptsDir.resolve(name);
                if (Files.exists(target)) {
                    continue;
                }
                Files.copy(file, target);
                System.out.println("[Skript Port] Imported " + gameDir.relativize(file) + " -> scripts/" + name);
            }
        }
    }

    private boolean isInsideHeavyDir(Path gameDir, Path file) {
        for (Path part : gameDir.relativize(file)) {
            String s = part.toString();
            if (s.equals("libraries") || s.equals("versions") || s.equals("cache") || s.equals(".cache")
                    || s.equals("logs") || s.equals("crash-reports") || s.equals("backups") || s.equals(".git")
                    || s.startsWith("world")) {
                return true;
            }
        }
        return false;
    }

    private void logScripts(Path gameDir, Path pluginsDir) throws IOException {
        Path scriptsDir = pluginsDir.resolve("Skript").resolve("scripts");
        System.out.println("[Skript Port] Server dir: " + gameDir);
        System.out.println("[Skript Port] Skript scripts dir: " + scriptsDir);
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
            }
        }
    }
}

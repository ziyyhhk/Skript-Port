package org.skriptport;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Runs before Minecraft starts. Installs the bundled Skript plugin jar into the
 * Skript folder so Cardboard's plugin loader picks it up during server startup,
 * migrates the old plugins/Skript layout, and makes sure scripts the owner
 * uploaded are where Skript looks for them.
 */
public class SkriptPortPreLaunch implements PreLaunchEntrypoint {

    private static final String EMBEDDED_SKRIPT = "/skript/Skript-2.17.2.jar";
    private static final String SKRIPT_FILE_NAME = "Skript-2.17.2.jar";
    private static final String OLD_JARS_DIR = ".skript-port-old";
    private static final String SKRIPT_FOLDER = "Skript";

    @Override
    public void onPreLaunch() {
        Path gameDir = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
        Path skriptDir = gameDir.resolve(SKRIPT_FOLDER);

        try {
            Files.createDirectories(skriptDir);
            migrateLegacyPlugins(gameDir, skriptDir);
            retireOldSkriptJars(skriptDir);
            installSkript(skriptDir);
            seedConfig(skriptDir);
            ensureDatabaseConfig(skriptDir);
            cleanupDefaultScript(skriptDir);
            importStrayScripts(gameDir, skriptDir);
            logScripts(gameDir, skriptDir);
        } catch (Exception e) {
            throw new RuntimeException("Skript Port failed to prepare " + skriptDir, e);
        }
    }

    /**
     * Older releases stored everything in plugins/ (plugins/Skript-*.jar and
     * plugins/Skript/...). Move those into the Skript folder and remove the old
     * plugins folder when it ends up empty.
     */
    private void migrateLegacyPlugins(Path gameDir, Path skriptDir) throws IOException {
        Path legacyPlugins = gameDir.resolve("plugins");
        if (!Files.isDirectory(legacyPlugins)) {
            return;
        }
        try (Stream<Path> stream = Files.list(legacyPlugins)) {
            for (Path entry : stream.toList()) {
                String name = entry.getFileName().toString();
                if (name.equals(SKRIPT_FOLDER) && Files.isDirectory(entry)) {
                    mergeDirectory(entry, skriptDir);
                } else if (name.startsWith("Skript-") && name.endsWith(".jar")) {
                    Path oldDir = skriptDir.resolve(OLD_JARS_DIR);
                    Files.createDirectories(oldDir);
                    Files.move(entry, oldDir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("[Skript Port] Moved old " + name + " to " + SKRIPT_FOLDER + "/" + OLD_JARS_DIR + "/");
                } else {
                    moveEntry(entry, skriptDir.resolve(name));
                }
            }
        }
        try (Stream<Path> remaining = Files.list(legacyPlugins)) {
            if (remaining.findAny().isEmpty()) {
                Files.delete(legacyPlugins);
                System.out.println("[Skript Port] Migrated plugins/ into " + SKRIPT_FOLDER + "/ and removed the old plugins folder");
            } else {
                System.out.println("[Skript Port] Left plugins/ in place because some files could not be migrated");
            }
        } catch (DirectoryNotEmptyException ignored) {
            System.out.println("[Skript Port] Left plugins/ in place because some files could not be migrated");
        }
    }

    private void mergeDirectory(Path sourceDir, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        try (Stream<Path> stream = Files.list(sourceDir)) {
            for (Path child : stream.toList()) {
                String name = child.getFileName().toString();
                Path target = targetDir.resolve(name);
                if (Files.isDirectory(child)) {
                    mergeDirectory(child, target);
                } else if (!Files.exists(target)) {
                    Files.createDirectories(target.getParent());
                    Files.move(child, target);
                } else {
                    System.out.println("[Skript Port] Kept existing " + target + " during migration");
                }
            }
        }
        try (Stream<Path> remaining = Files.list(sourceDir)) {
            if (remaining.findAny().isEmpty()) {
                Files.delete(sourceDir);
            }
        } catch (DirectoryNotEmptyException ignored) {
        }
    }

    private void moveEntry(Path source, Path target) throws IOException {
        if (Files.isDirectory(source) && Files.isDirectory(target)) {
            mergeDirectory(source, target);
            return;
        }
        if (!Files.exists(target)) {
            Files.createDirectories(target.getParent());
            Files.move(source, target);
        } else if (Files.isDirectory(source)) {
            mergeDirectory(source, target);
        } else {
            System.out.println("[Skript Port] Left " + source + " in plugins/ because " + target + " already exists");
        }
    }

    /**
     * Two Skript versions in Skript/ would load twice and explode. Move any
     * other Skript-*.jar into Skript/.skript-port-old (never deleted).
     */
    private void retireOldSkriptJars(Path skriptDir) throws IOException {
        try (Stream<Path> stream = Files.list(skriptDir)) {
            for (Path file : stream.toList()) {
                String name = file.getFileName().toString();
                if (name.startsWith("Skript-") && name.endsWith(".jar") && !name.equals(SKRIPT_FILE_NAME)) {
                    Path oldDir = skriptDir.resolve(OLD_JARS_DIR);
                    Files.createDirectories(oldDir);
                    Files.move(file, oldDir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("[Skript Port] Moved old " + name + " to " + SKRIPT_FOLDER + "/" + OLD_JARS_DIR + "/");
                }
            }
        }
    }

    /**
     * Installs (or updates) the embedded Skript jar in Skript/. Existing
     * installs get the current jar so fixes in the bundled Skript patch apply.
     */
    private void installSkript(Path skriptDir) throws Exception {
        Path target = skriptDir.resolve(SKRIPT_FILE_NAME);
        try (InputStream in = SkriptPortPreLaunch.class.getResourceAsStream(EMBEDDED_SKRIPT)) {
            if (in == null) {
                throw new IllegalStateException("Embedded Skript jar missing from mod: " + EMBEDDED_SKRIPT);
            }
            byte[] embedded = in.readAllBytes();
            if (Files.isRegularFile(target) && Arrays.equals(Files.readAllBytes(target), embedded)) {
                return;
            }
            Path tmp = skriptDir.resolve(SKRIPT_FILE_NAME + ".tmp");
            Files.write(tmp, embedded);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[Skript Port] Installed " + SKRIPT_FILE_NAME + " into " + skriptDir);
        }
    }

    /**
     * Skript refuses to enable on server platforms it does not recognize as
     * Paper/Spigot. Cardboard is one of those, so pre-seed the config with the
     * platform override on first run. An existing config is never touched.
     */
    private void seedConfig(Path skriptDir) throws Exception {
        Path config = skriptDir.resolve("config.sk");
        if (Files.exists(config)) {
            return;
        }
        Files.createDirectories(skriptDir);
        Files.writeString(config,
                "# Created by Skript Port\n" +
                "allow unsafe platforms: true\n" +
                "\n" +
                databaseSection());
    }

    private static String databaseSection() {
        return "databases:\n" +
                "\tdatabase 1:\n" +
                "\t\ttype: disabled\n" +
                "\t\tpattern: .*\n" +
                "\t\tmonitor changes: false\n" +
                "\t\tmonitor interval: 20 seconds\n" +
                "\t\tfile: ./Skript/variables.db\n" +
                "\t\tbackup interval: 2 hours\n" +
                "\t\tbackups to keep: -1\n" +
                "\tdefault:\n" +
                "\t\ttype: CSV\n" +
                "\t\tpattern: .*\n" +
                "\t\tfile: ./Skript/variables.csv\n" +
                "\t\tbackup interval: 2 hours\n" +
                "\t\tbackups to keep: -1\n";
    }

    /**
     * Skript's default config stores variables in ./plugins/Skript/variables.csv.
     * Migrated configs either still point there or have no databases section at
     * all (Skript would then add its default plugins path). Point every database
     * file at ./Skript/ and add a databases section when one is missing.
     */
    private void ensureDatabaseConfig(Path skriptDir) throws IOException {
        Path config = skriptDir.resolve("config.sk");
        if (!Files.isRegularFile(config)) {
            return;
        }
        List<String> lines = Files.readAllLines(config);
        boolean changed = false;
        boolean hasDatabases = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();
            if (line.startsWith("databases:")) {
                hasDatabases = true;
            }
            if (!trimmed.startsWith("file:") || !line.contains("plugins")) {
                continue;
            }
            String updated = line.replace("plugins/Skript/", "Skript/").replace("plugins\\Skript\\", "Skript\\");
            if (!updated.equals(line)) {
                lines.set(i, updated);
                changed = true;
            }
        }
        if (!hasDatabases) {
            lines.add("");
            lines.addAll(Arrays.asList(databaseSection().split("\n")));
            changed = true;
        }
        if (changed) {
            Files.write(config, lines);
            System.out.println("[Skript Port] Updated variable database settings in " + config);
        }
    }

    /**
     * v1.0.4 installed an sp-drop-lock.sk reference script; remove it again if
     * it is still the untouched file we generated.
     */
    private void cleanupDefaultScript(Path skriptDir) throws IOException {
        Path file = skriptDir.resolve("scripts").resolve("sp-drop-lock.sk");
        if (!Files.exists(file)) {
            return;
        }
        List<String> lines = Files.readAllLines(file);
        if (!lines.isEmpty() && lines.get(0).startsWith("# Installed by Skript Port")) {
            Files.delete(file);
            System.out.println("[Skript Port] Removed previously installed sp-drop-lock.sk");
        }
    }

    /**
     * Finds script files that were uploaded somewhere else and puts them into
     * Skript/scripts, where Skript actually loads them from. Also renames
     * aa.sk.txt style files, which Skript silently ignores.
     */
    private void importStrayScripts(Path gameDir, Path skriptDir) throws IOException {
        Path scriptsDir = skriptDir.resolve("scripts");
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
                // Never import Skript's own config.sk / features.sk / backups.
                if (file.startsWith(skriptDir)) {
                    continue;
                }
                if (isInsideHeavyDir(gameDir, file)) {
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
                System.out.println("[Skript Port] Imported " + gameDir.relativize(file) + " -> " + SKRIPT_FOLDER + "/scripts/" + name);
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

    private void logScripts(Path gameDir, Path skriptDir) throws IOException {
        Path scriptsDir = skriptDir.resolve("scripts");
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

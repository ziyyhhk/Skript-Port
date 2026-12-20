# Skript Port

Run [Skript](https://github.com/SkriptLang/Skript) scripts on a **Fabric 26.1** server, Paper-style.

Skript Port is a single server-side Fabric mod that bundles:

- [Cardboard](https://modrinth.com/mod/cardboard) - the Bukkit/Spigot/Paper API implementation for Fabric
- [iCommonLib](https://modrinth.com/mod/icommon) - library required by Cardboard
- [Skript 2.17.2](https://github.com/SkriptLang/Skript) - the scripting plugin, installed into the `Skript/` folder automatically

Players **do not** need to install anything - it is a server-side mod only.

## Install

1. Install Fabric Loader 0.20.1+ and Fabric API for Minecraft 26.1 on your server.
2. Drop `skript-port-<version>.jar` into the `mods/` folder.
3. Start the server once - the `Skript/` folder is created automatically:

   ```
   Skript/
     Skript-2.17.2.jar   <- bundled engine (do not edit)
     config.sk
     features.sk
     scripts/            <- put your .sk scripts here
     lang/
     aliases/
   ```

4. Put your scripts in `Skript/scripts/` and use `/sk reload <script>`:
   - `/sk reload all` - live reload every script
   - `/sk play <script>` - run a script by hand
   - `/sk info`, `/sk help`, `/sk effect` - the usual Skript commands

Everything Skript needs lives in the `Skript/` folder. The bundled Cardboard engine loads Skript from there, so no `plugins/` folder is created. Upgrading from an older Skript Port automatically moves `plugins/Skript-*.jar` and `plugins/Skript/` into `Skript/` and removes the old folder.

Everything Skript supports on Paper is provided by Cardboard's Paper API implementation.

## Build

GitHub Actions builds the jar on every push (see `.github/workflows/build.yml`). Locally:

```
./gradlew build
```

The mod jar lands in `build/libs/`.

## Licenses

- Skript Port: GPL-3.0
- Skript: GPL-3.0 (bundled unmodified)
- Cardboard: GPL-3.0 AND MIT (bundled via Fabric Jar-in-Jar, patched at build time)
- iCommonLib: CC0-1.0

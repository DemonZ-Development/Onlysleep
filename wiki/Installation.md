# Installation

## Requirements

- **Java 25+**
- **Paper, Folia, Purpur, Spigot, Bukkit:** Minecraft `26.1.2` - `26.4` (`1.21.x` and older versions are not supported from `1.5.1`)
- **Fabric (server-side):** Minecraft `26.4`, Fabric Loader `>=0.20.0`, Fabric API `0.169.4+26.4`
- **Dependencies:** Standalone on Paper/Folia/Spigot (PlaceholderAPI, EssentialsX, and CMI are optional)

---

## Step-by-Step Installation

### 1. Download the Plugin

Get the latest `Onlysleep-*.jar` from one of these sources:

| Platform | Link |
|----------|------|
| **Modrinth** | [https://modrinth.com/plugin/onlysleep](https://modrinth.com/plugin/onlysleep) |
| **DemonZ** | [https://demonz.org/projects/onlysleep](https://demonz.org/projects/onlysleep) |
| **Hangar** | [https://hangar.papermc.io/DemonZ-Development/OnlySleep](https://hangar.papermc.io/DemonZ-Development/OnlySleep) |
| **CurseForge (Bukkit / Paper)** | [https://www.curseforge.com/minecraft/bukkit-plugins/onlysleep](https://www.curseforge.com/minecraft/bukkit-plugins/onlysleep) |
| **CurseForge (Fabric)** | [https://www.curseforge.com/minecraft/mc-mods/onlysleep](https://www.curseforge.com/minecraft/mc-mods/onlysleep) |
| **GitHub Releases** | [https://github.com/DemonZ-Development/Onlysleep/releases](https://github.com/DemonZ-Development/Onlysleep/releases) |

### 2. Install the Plugin or Mod

1. Stop your server (avoid `/reload`; a full restart is safer)
2. Place `Onlysleep-1.5.1.jar` into `plugins/` (Paper/Folia/Spigot) or place `Onlysleep-Fabric-1.5.1.jar` alongside Fabric API into `mods/` (Fabric `26.4`)
3. Start your server

### 3. Verify Installation

Check the server console for a message like:

```
[Onlysleep] Detected platform: Paper
[Onlysleep] bStats metrics initialized (ID: 31415)
[Onlysleep] Onlysleep v1.5.1 by Demonz Development enabled!
[Onlysleep] Running on Paper 26.4
```

### 4. Configure

Edit `plugins/Onlysleep/config.yml` to customize the plugin to your needs.

After making changes, run `/onlysleep reload` to apply them without restarting the server.

---

## Optional: PlaceholderAPI

If you want to use Onlysleep's placeholders in other plugins (like scoreboards, nametags, etc.):

1. Download and install [PlaceholderAPI](https://placeholderapi.com/)
2. Restart your server
3. Onlysleep will automatically detect PlaceholderAPI and register its placeholders
4. Use any of the [available placeholders](Placeholders) in your other plugins

---

## Optional: Building from Source

See the [Building from Source](Building) guide for instructions on compiling the plugin yourself.

---

## Updating

To update Onlysleep:

1. Download the latest version
2. Stop your server
3. Replace the old `Onlysleep-*.jar` with the new one
4. Start your server

> **Note:** Configuration files are preserved across updates as long as you don't delete the `plugins/Onlysleep/` folder.

---

## Troubleshooting

**Problem:** Plugin doesn't load / "Plugin Onlysleep vX has failed to load"
- Ensure you're running Minecraft `26.1.2` - `26.4` (Paper/Folia/Spigot) or Minecraft `26.4` (Fabric)
- Check that Java 25+ is installed (run `java -version` on your server)
- Check the console for specific error messages

**Problem:** `/onlysleep` command not found
- Ensure the plugin loaded successfully (check console)
- Try restarting your server

**Problem:** Placeholders not working
- Ensure PlaceholderAPI is installed
- Ensure PlaceholderAPI loaded before Onlysleep (check plugin load order)
- Check that you're using the correct placeholder syntax (`%onlysleep_sleeping%`)

See the [FAQ](FAQ) page for more common issues.

<div align="center">

![Onlysleep](assets/banner.webp)

# Onlysleep

**One player sleeps. Everyone wakes up.**

[![Modrinth](https://img.shields.io/modrinth/dt/onlysleep?color=00d875&label=Modrinth&logo=modrinth)](https://modrinth.com/plugin/onlysleep)
[![Hangar](https://img.shields.io/badge/Hangar-Download-blue?logo=data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxNiIgaGVpZ2h0PSIxNiIgdmlld0JveD0iMCAwIDE2IDE2Ij48cGF0aCBmaWxsPSIjZmZmIiBkPSJNOCAwQTMuNTggMy41OCAwIDAgMCA0LjUgMy41djQuNUgzdjguNWgxMFY4aC0xLjVWMy41QTMuNTggMy41OCAwIDAgMCA4IDB6bTAgMWEyLjUgMi41IDAgMCAxIDIuNSAyLjV2NC41aC01VjMuNUEyLjUgMi41IDAgMCAxIDggMXoiLz48L3N2Zz4=)](https://hangar.papermc.io/DemonZ-Development/OnlySleep)
[![bStats](https://img.shields.io/badge/bStats-31415-ff69b4)](https://bstats.org/plugin/bukkit/OnlySleep/31415)
[![Build](https://github.com/DemonZ-Development/Onlysleep/actions/workflows/build.yml/badge.svg)](https://github.com/DemonZ-Development/Onlysleep/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)

**Paper / Folia / Purpur / Spigot / Bukkit:** `26.1.2` - `26.4` · **Fabric (server-side):** `26.4` · **Java:** `25+`

</div>

---

## Overview

Onlysleep lets your server skip the night and clear storms as soon as one player enters a bed, or once a custom percentage of eligible players sleeps. World counts, skip timers, and cooldowns stay separate per world so sleeping in `world_nether` or an alternate dimension does not skip the Overworld.

Onlysleep `1.5.1` targets **Java 25 or newer**. Minecraft `1.21.x` and earlier versions are not supported on the `1.5.x` line (use the `legacy-1.20.x` branch or pre-`1.5.0` releases for older servers).

## Supported Platforms

| Platform / Loader | Artifact | Minecraft | Dependencies |
|-------------------|----------|-----------|--------------|
| Paper, Folia, Purpur, Spigot, Bukkit | `Onlysleep-1.5.1.jar` | `26.1.2` - `26.4` | Standalone (PlaceholderAPI, EssentialsX, CMI optional) |
| Fabric (server-side) | `Onlysleep-Fabric-1.5.1.jar` | `26.4` | Fabric Loader `>=0.20.0`, Fabric API (`0.169.4+26.4`) |

## Features

- **Configurable thresholds:** One-player sleep by default (`sleep-percentage: 0`), or any share up to `100`
- **Per-world state:** Tracks sleepers, delays, and `skip-cooldown-seconds` per world
- **Transition modes:** Switch between `instant`, `speed`, and `gradual` dawn skips
- **Weather handling:** Clear rain (`clear-weather`) and thunder (`clear-thunder`) with separate flags
- **Player feedback:** Boss bar, sleeper-filtered action bar, custom progress bar, titles, and sound cues
- **Eligible player filters:** Built-in AFK timer, creative/spectator/flying filters, excluded game modes, disabled worlds, and `onlysleep.exempt`
- **Gamerule sync:** Overrides `playersSleepingPercentage` in active worlds when `manage-gamerule` is enabled
- **Dual-source update checks:** Queries Modrinth and DemonZ filtered by platform and Minecraft version

**Paper, Folia, and Spigot extras:**
- Native Folia region, global, and entity scheduler dispatch (`folia-supported: true`)
- PlaceholderAPI expansion with 19 placeholders
- EssentialsX and CMI AFK checks
- Optional anonymous bStats metrics (`ID: 31415`)

**Fabric notes:**
- Skips client init (`Onlysleep-Fabric-1.5.1.jar` runs server-side)
- Bundles `fabric-permissions-api` `0.7.2` (LuckPerms support with OP level `2` fallback)
- Stores JSON settings in `config/onlysleep/config.json` and `config/onlysleep/messages.json`
- Dispatches `SleepStartEvent`, `SleepCancelEvent`, and `NightSkipEvent` plus `OnlysleepFabricAPI`

## Installation

### Paper, Folia, Purpur, and Spigot

1. Download `Onlysleep-1.5.1.jar` from [Modrinth](https://modrinth.com/plugin/onlysleep), [Hangar](https://hangar.papermc.io/DemonZ-Development/OnlySleep), [CurseForge](https://www.curseforge.com/minecraft/bukkit-plugins/onlysleep), or [GitHub Releases](https://github.com/DemonZ-Development/Onlysleep/releases).
2. Drop it into `plugins/` and start your server (`Java 25+`, Minecraft `26.1.2` - `26.4`).
3. Edit `plugins/Onlysleep/config.yml` or `plugins/Onlysleep/messages.yml` and run `/onlysleep reload`.

### Fabric (`26.4`)

1. Download `Onlysleep-Fabric-1.5.1.jar` from [Modrinth](https://modrinth.com/plugin/onlysleep), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/onlysleep), or [GitHub Releases](https://github.com/DemonZ-Development/Onlysleep/releases).
2. Place it alongside Fabric API `0.169.4+26.4` in your dedicated server `mods/` folder (`Fabric Loader >=0.20.0`, `Java 25+`).
3. Edit `config/onlysleep/config.json` or `config/onlysleep/messages.json` and run `/onlysleep reload`.

## Configuration

| Setting | Default | Description |
|---------|---------|-------------|
| `sleep-percentage` | `0` | Eligible sleeper ratio required (`0` = one player) |
| `skip-delay-ticks` | `60` | Delay before night skip runs (`20` ticks = 1 second) |
| `skip-type` | `instant` | `instant`, `speed`, or `gradual` |
| `gradual-skip-speed-ticks` | `30` | Ticks added per tick during `gradual` skips |
| `skip-cooldown-seconds` | `0` | Wait window between skips in the same world |
| `per-world-sleep` | `true` | Count sleepers per world (`false` counts across worlds) |
| `clear-weather` | `true` | Clear rain when night skips |
| `clear-thunder` | `true` | Clear thunder on its own flag |
| `manage-gamerule` | `true` | Override `playersSleepingPercentage` in enabled worlds |

See [`config.yml`](src/main/resources/config.yml), [`messages.yml`](src/main/resources/messages.yml), and Fabric [`config.json`](fabric/src/main/resources/onlysleep-defaults/config.json) for all keys.

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/onlysleep` | Show help | `onlysleep.command` |
| `/onlysleep help` | Show help menu | `onlysleep.command` |
| `/onlysleep info` | Show version and links | `onlysleep.info` |
| `/onlysleep status` | Show live world status and config | `onlysleep.status` |
| `/onlysleep reload` | Reload configuration and messages | `onlysleep.reload` |
| `/onlysleep update` | Check Modrinth and DemonZ for updates | `onlysleep.update` |
| `/onlysleep skip [world]` | Force-skip night or storm | `onlysleep.skip` |
| `/onlysleep set <option> <value>` | Save a config value in game | `onlysleep.config` |
| `/onlysleep get <option>` | Print a config value | `onlysleep.status` |
| `/onlysleep toggle <option>` | Flip a boolean config value | `onlysleep.config` |
| `/onlysleep world <enable\|disable\|list> [world]` | Manage disabled worlds | `onlysleep.world` |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | Manage excluded game modes | `onlysleep.gamemode` |
| `/onlysleep dump [paste]` | Save diagnostics or upload with `paste` | `onlysleep.dump` |

**Aliases:** `/os`, `/sleep`

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `onlysleep.*` | OP | Admin permissions (`onlysleep.exempt` excluded) |
| `onlysleep.command` | Everyone | Open `/onlysleep` and its help menu |
| `onlysleep.info` | OP | View plugin info |
| `onlysleep.reload` | OP | Reload config files |
| `onlysleep.status` | OP | View `/onlysleep status` and `/onlysleep get` |
| `onlysleep.exempt` | None | Exclude a player from sleep math |
| `onlysleep.update` | OP | Run `/onlysleep update` and receive join notices |
| `onlysleep.config` | OP | Change options with `set` and `toggle` |
| `onlysleep.world` | OP | Manage disabled worlds |
| `onlysleep.gamemode` | OP | Manage excluded game modes |
| `onlysleep.dump` | OP | Generate diagnostic dumps |
| `onlysleep.skip` | OP | Force-skip night or storm |
| `onlysleep.admin` | OP | Alias granting all admin permission nodes |

## PlaceholderAPI (Paper, Folia, Spigot)

When [PlaceholderAPI](https://placeholderapi.com/) is present, Onlysleep registers 19 placeholders:

| Placeholder | Description |
|-------------|-------------|
| `%onlysleep_sleeping%` | Sleeping count in the player's world |
| `%onlysleep_required%` | Required sleepers in the player's world |
| `%onlysleep_percentage%` | Configured sleep percentage |
| `%onlysleep_total%` | Total eligible players in the player's world |
| `%onlysleep_progress%` | Completion percent (`0`-`100`) |
| `%onlysleep_progress_bar%` | Formatted progress bar |
| `%onlysleep_sleeping_names%` | Comma-separated sleeping player names |
| `%onlysleep_status%` | Player state (`Sleeping`, `AFK`, or `Awake`) |
| `%onlysleep_is_sleeping%` | `true` or `false` |
| `%onlysleep_is_night%` | `true` or `false` |
| `%onlysleep_is_sleepable%` | `true` or `false` during night or storm |
| `%onlysleep_skipping%` | `true` or `false` when a skip is active |
| `%onlysleep_enabled%` | `true` or `false` if sleep is active in the world |
| `%onlysleep_afk%` | `true` or `false` based on AFK state |
| `%onlysleep_version%` | Plugin version |
| `%onlysleep_platform%` | Platform (`Folia`, `Paper`, `Spigot`, or `Bukkit`) |
| `%onlysleep_world_sleeping_<world>%` | Sleeping count in a named world |
| `%onlysleep_world_required_<world>%` | Required sleepers in a named world |
| `%onlysleep_world_total_<world>%` | Eligible total in a named world |

## Building from Source

```bash
git clone https://github.com/DemonZ-Development/Onlysleep.git
cd Onlysleep
./gradlew clean build
```

Gradle builds `build/libs/Onlysleep-1.5.1.jar` for Paper/Folia/Spigot and `fabric/build/libs/Onlysleep-Fabric-1.5.1.jar` for Fabric (`Java 25+` required).

## Paper Developer API

```java
Onlysleep plugin = Onlysleep.getInstance();
SleepManager sleepManager = plugin.getSleepManager();

boolean sleeping = sleepManager.isPlayerSleeping(player);
int required = sleepManager.getRequiredSleepingCount(world);
int current  = sleepManager.getSleepingCount(world);
boolean skipping = sleepManager.isSkipScheduled(world);
```

## bStats (Paper, Folia, Spigot)

This plugin sends anonymous metrics via [bStats](https://bstats.org/plugin/bukkit/OnlySleep/31415). Disable telemetry in `plugins/bStats/config.yml`.

[![bStats](https://bstats.org/signatures/bukkit/OnlySleep.svg)](https://bstats.org/plugin/bukkit/OnlySleep/31415)

## Links

- [Website & Project Page](https://demonz.org/projects/onlysleep)
- [Documentation Wiki](https://github.com/DemonZ-Development/Onlysleep/wiki)
- [Modrinth](https://modrinth.com/plugin/onlysleep)
- [Hangar](https://hangar.papermc.io/DemonZ-Development/OnlySleep)
- [CurseForge (Bukkit / Paper)](https://www.curseforge.com/minecraft/bukkit-plugins/onlysleep)
- [CurseForge (Fabric)](https://www.curseforge.com/minecraft/mc-mods/onlysleep)
- [GitHub](https://github.com/DemonZ-Development/Onlysleep)
- [Discord](https://discord.gg/qkvkEaPryF)
- [X (Twitter)](https://x.com/DemonZ_Dev)
- [YouTube](https://www.youtube.com/@DemonzDevelopment)
- [demonzdevelopment@gmail.com](mailto:demonzdevelopment@gmail.com)

---

## Sponsored By

<div align="center">
  <a href="https://nexeu.zip">
    <img src="https://whodoesntloveavatars.s3.fra.databucket.eu/assets/promo.png" alt="Nexeu Sponsor" width="600px">
  </a>
  <br>
  Server hosting for this project is sponsored by <a href="https://nexeu.zip"><b>Nexeu Hosting</b></a>.
</div>

---

## License

MIT - see [LICENSE](LICENSE).

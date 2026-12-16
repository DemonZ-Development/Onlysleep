# CurseForge Listings

Onlysleep ships separate artifacts for CurseForge Bukkit Plugins (`Onlysleep-1.5.1.jar`) and CurseForge Minecraft Mods (`Onlysleep-Fabric-1.5.1.jar`). Copy the matching section below into each project's CurseForge description.

---

## Bukkit Plugins (`https://www.curseforge.com/minecraft/bukkit-plugins/onlysleep`)

![Onlysleep](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/banner.webp)

# Onlysleep (Paper, Folia, Purpur, Spigot, Bukkit)

**One player sleeps. Everyone wakes up.**

Onlysleep lets players skip the night and clear storms without waiting for everyone online to enter a bed. Keep the default single-sleeper threshold or configure any percentage from `0` to `100` per world.

## Requirements

- **Minecraft:** `26.1.2` - `26.4` (`1.21.x` and older versions are not supported from `1.5.1`)
- **Java:** `25` or newer
- **Server Software:** Paper, Folia, Purpur, Spigot, or Bukkit
- **Dependencies:** None (PlaceholderAPI, EssentialsX, and CMI are optional)

## Features

- **Flexible thresholds:** Skip night with one sleeper (`sleep-percentage: 0`) or any ratio up to `100%`
- **Per-world state:** Isolate sleeper counts, skip timers, and cooldowns per dimension (`per-world-sleep`)
- **Weather options:** Clear rain (`clear-weather`) and thunder (`clear-thunder`) with separate flags
- **Transition modes:** Pick `instant`, `speed`, or `gradual` night advancement
- **Folia threading:** Native `RegionScheduler`, `GlobalRegionScheduler`, and entity scheduler support (`folia-supported: true`)
- **Player feedback:** Boss bar countdowns, sleeper action bars, progress bars, titles, and sounds
- **Player filters:** Built-in AFK detection, optional EssentialsX and CMI checks, creative/spectator/flying filters, and `onlysleep.exempt`
- **Gamerule handling:** Manages `playersSleepingPercentage` in active worlds when `manage-gamerule` is enabled
- **PlaceholderAPI:** Registers 19 placeholders (`%onlysleep_status%` reports `Sleeping`, `AFK`, or `Awake`)
- **Update alerts & bStats:** Async checks via Modrinth and DemonZ plus opt-out bStats metrics (`ID: 31415`)

## Installation

1. Download `Onlysleep-1.5.1.jar` for **Minecraft `26.1.2` - `26.4`**.
2. Move the JAR into your server `plugins/` directory.
3. Start the server, then configure `plugins/Onlysleep/config.yml` and `plugins/Onlysleep/messages.yml`.
4. Reload settings in game with `/onlysleep reload`.

## Commands & Permissions

Command aliases: `/onlysleep`, `/os`, `/sleep`.

| Command | Purpose | Permission | Default |
|---------|---------|------------|---------|
| `/onlysleep` / `/onlysleep help` | Show command reference | `onlysleep.command` | Everyone |
| `/onlysleep info` | Show version and links | `onlysleep.info` | OP |
| `/onlysleep status` | Show platform telemetry and world state | `onlysleep.status` | OP |
| `/onlysleep reload` | Reload config and message files | `onlysleep.reload` | OP |
| `/onlysleep update` | Check Modrinth and DemonZ for updates | `onlysleep.update` | OP |
| `/onlysleep skip [world]` | Force-skip night or storm | `onlysleep.skip` | OP |
| `/onlysleep set <option> <value>` | Edit and save a config key | `onlysleep.config` | OP |
| `/onlysleep get <option>` | Print a config value | `onlysleep.status` | OP |
| `/onlysleep toggle <option>` | Toggle a boolean setting | `onlysleep.config` | OP |
| `/onlysleep world <enable\|disable\|list> [world]` | Manage disabled worlds | `onlysleep.world` | OP |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | Manage excluded game modes | `onlysleep.gamemode` | OP |
| `/onlysleep dump [paste]` | Save diagnostics or upload with `paste` | `onlysleep.dump` | OP |

Additional permissions: `onlysleep.*`, `onlysleep.admin`, and `onlysleep.exempt` (default `false` so operators count toward sleep math unless exempted).

---

## Minecraft Mods - Fabric (`https://www.curseforge.com/minecraft/mc-mods/onlysleep`)

![Onlysleep](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/banner.webp)

# Onlysleep (Fabric)

**One player sleeps. Everyone wakes up.**

Onlysleep for Fabric skips nights and storms when a single player enters a bed, or once your custom player percentage is reached. Sleep counts, skip cooldowns, and gamerule overrides run server-side per dimension.

## Requirements

- **Minecraft:** `26.4` (`1.21.x` and earlier versions are not supported from `1.5.1`)
- **Environment:** Dedicated server (`Onlysleep-Fabric-1.5.1.jar` is server-side; client init is skipped)
- **Java:** `25` or newer
- **Mod Loader:** Fabric Loader `>=0.20.0`
- **Dependencies:** Fabric API (`0.169.4+26.4`), with `fabric-permissions-api` `0.7.2` bundled inside the JAR

## Features

- **Threshold options:** Single-sleeper default (`sleep-percentage: 0`), or any threshold from `0` to `100`
- **Per-world rules:** Independent sleep counting, delays, and `skip-cooldown-seconds` per dimension
- **Weather handling:** Clear rain (`clear-weather`) and thunder (`clear-thunder`) with separate settings
- **Skip styles:** Use `instant`, `speed`, or `gradual` transitions with `gradual-skip-speed-ticks`
- **Visual & audio feedback:** Boss bar countdown, sleeper-filtered action bar, custom progress bar, titles, and sound events
- **Built-in filtering:** AFK inactivity tracker, spectator/flying/creative filters, disabled game modes, disabled worlds, and `onlysleep.exempt`
- **LuckPerms & OP support:** Resolves `onlysleep.*` permission nodes via `fabric-permissions-api` with OP level `2` fallback
- **JSON configuration:** Manages settings in `config/onlysleep/config.json` and `config/onlysleep/messages.json`
- **Fabric events & API:** Dispatches `SleepStartEvent`, `SleepCancelEvent`, and `NightSkipEvent` alongside `OnlysleepFabricAPI`
- **Update checker:** Checks Modrinth and DemonZ (`26.4` stable channel) on startup, operator join, or `/onlysleep update`

## Installation

1. Install Fabric Loader `0.20.1+` and Fabric API `0.169.4+26.4` on a **Java 25+** Minecraft **`26.4`** server.
2. Drop `Onlysleep-Fabric-1.5.1.jar` into `mods/`.
3. Restart the server and edit `config/onlysleep/config.json` or `config/onlysleep/messages.json`.
4. Run `/onlysleep reload` in console or chat to apply changes.

## Commands & Permissions

Command aliases: `/onlysleep`, `/os`, `/sleep`.

| Command | Purpose | Permission | Default |
|---------|---------|------------|---------|
| `/onlysleep` / `/onlysleep help` | Show command reference | `onlysleep.command` | Everyone |
| `/onlysleep info` | Show mod version and links | `onlysleep.info` | OP level 2 |
| `/onlysleep status` | Show live dimension counts and timers | `onlysleep.status` | OP level 2 |
| `/onlysleep reload` | Reload JSON config and messages | `onlysleep.reload` | OP level 2 |
| `/onlysleep update` | Check Modrinth and DemonZ for updates | `onlysleep.update` | OP level 2 |
| `/onlysleep skip [world]` | Force-skip night or storm | `onlysleep.skip` | OP level 2 |
| `/onlysleep set <option> <value>` | Edit and save a setting | `onlysleep.config` | OP level 2 |
| `/onlysleep get <option>` | Print a setting value | `onlysleep.status` | OP level 2 |
| `/onlysleep toggle <option>` | Flip a boolean setting | `onlysleep.config` | OP level 2 |
| `/onlysleep world <enable\|disable\|list> [world]` | Manage disabled dimensions | `onlysleep.world` | OP level 2 |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | Manage excluded game modes | `onlysleep.gamemode` | OP level 2 |
| `/onlysleep dump [paste]` | Save diagnostics or upload with `paste` | `onlysleep.dump` | OP level 2 |

Grant `onlysleep.exempt` through a permissions mod such as LuckPerms to exclude a player from sleep math.

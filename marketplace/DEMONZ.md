![Onlysleep](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/demonz-banner.png)

# Onlysleep

**One player sleeps. Everyone wakes up.**

Onlysleep skips nights and storms when a single player goes to bed, or once your configured share of eligible players sleeps. Counts, delays, and skip cooldowns stay isolated per world so activity in one dimension does not disrupt another.

## Compatibility

Onlysleep `1.5.1` requires **Java 25 or newer**. Minecraft `1.21.x` and older releases are not supported on the `1.5.x` line.

| Platform | Artifact | Minecraft Versions | Notes |
|----------|----------|--------------------|-------|
| Paper, Folia, Purpur, Spigot, Bukkit | `Onlysleep-1.5.1.jar` | `26.1.2` - `26.4` | Folia schedulers, PlaceholderAPI (`19` placeholders), EssentialsX/CMI AFK, bStats |
| Fabric (server-side) | `Onlysleep-Fabric-1.5.1.jar` | `26.4` | Fabric Loader `>=0.20.0`, Fabric API (`0.169.4+26.4`), bundled `fabric-permissions-api` |

## What Onlysleep Ships

- **Flexible sleep percentage:** One-player sleep by default (`sleep-percentage: 0`), or any target from `0` to `100`
- **Three skip transitions:** `instant`, `speed`, and `gradual` dawn transitions plus optional `skip-cooldown-seconds`
- **Weather rules:** Separate toggles for rain (`clear-weather`) and thunder (`clear-thunder`)
- **UI & audio feedback:** Boss bar, sleeper-filtered action bar, customizable progress bar, screen titles, and sounds
- **Player filters:** Built-in AFK timer (plus EssentialsX/CMI on Paper/Spigot), spectator/flying/creative filters, excluded game modes, disabled worlds, and `onlysleep.exempt`
- **Gamerule protection:** Overrides `playersSleepingPercentage` while active so vanilla sleep counts stay aligned
- **Dual-source updater:** Queries `https://demonz.org/api/projects/onlysleep/updates` and Modrinth filtered by loader and Minecraft version

## Installation

### Paper, Folia, Purpur, and Spigot

1. Download `Onlysleep-1.5.1.jar` and move it to `plugins/`.
2. Start the server on Java 25+ (`26.1.2` - `26.4`).
3. Edit `plugins/Onlysleep/config.yml` or `plugins/Onlysleep/messages.yml` and apply changes with `/onlysleep reload`.

### Fabric

1. Download `Onlysleep-Fabric-1.5.1.jar` alongside Fabric API `0.169.4+26.4` (`loader >=0.20.0`, Java `25+`, Minecraft `26.4`).
2. Drop both into your dedicated server `mods/` folder.
3. Edit `config/onlysleep/config.json` or `config/onlysleep/messages.json` and run `/onlysleep reload`.

## Commands & Permissions

**Aliases:** `/onlysleep`, `/os`, `/sleep`

| Command | Description | Permission | Default |
|---------|-------------|------------|---------|
| `/onlysleep` / `/onlysleep help` | Show help menu | `onlysleep.command` | Everyone |
| `/onlysleep info` | View version and project links | `onlysleep.info` | OP |
| `/onlysleep status` | View live world sleep counts and config | `onlysleep.status` | OP |
| `/onlysleep reload` | Reload config and messages | `onlysleep.reload` | OP |
| `/onlysleep update` | Check DemonZ and Modrinth for updates | `onlysleep.update` | OP |
| `/onlysleep skip [world]` | Force-skip night or storm | `onlysleep.skip` | OP |
| `/onlysleep set <option> <value>` | Save a config option in game | `onlysleep.config` | OP |
| `/onlysleep get <option>` | Print a config option | `onlysleep.status` | OP |
| `/onlysleep toggle <option>` | Flip a boolean config option | `onlysleep.config` | OP |
| `/onlysleep world <enable\|disable\|list> [world]` | Manage disabled worlds | `onlysleep.world` | OP |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | Manage excluded game modes | `onlysleep.gamemode` | OP |
| `/onlysleep dump [paste]` | Create a local dump or upload it | `onlysleep.dump` | OP |

Additional permissions: `onlysleep.*`, `onlysleep.admin`, and `onlysleep.exempt` (default `false` so operators still count toward sleep totals).

---

[![Nexeu Hosting](https://whodoesntloveavatars.s3.fra.databucket.eu/assets/promo.png)](https://nexeu.zip)

Server hosting for this project is sponsored by [Nexeu Hosting](https://nexeu.zip).

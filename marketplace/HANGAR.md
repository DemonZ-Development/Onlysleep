![Onlysleep](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/banner.webp)

# Onlysleep

**One player sleeps. Everyone wakes up.**

Onlysleep skips nights and storms when a single player goes to bed, or when a configured share of eligible players sleeps. World counts, delays, and skip cooldowns remain separate per dimension so activity in one world does not skip another.

---

## Requirements

- **Minecraft:** `26.1.2` - `26.4` (`1.21.x` and older releases are not supported from `1.5.1`)
- **Java:** `25` or newer
- **Platforms:** Paper, Folia, Purpur, Spigot, and Bukkit (`Onlysleep-1.5.1.jar`)
- **Dependencies:** None (PlaceholderAPI, EssentialsX, and CMI are optional)

---

## Features

- **Flexible thresholds:** One-player sleep by default (`sleep-percentage: 0`), or any custom ratio up to `100`
- **Per-world sleep state:** Separate player counts, skip delays, and `skip-cooldown-seconds` per world
- **Skip transitions:** Choose `instant`, `speed`, or `gradual` dawn transitions
- **Weather rules:** Clear rain (`clear-weather`) and thunder (`clear-thunder`) with separate flags
- **Native Folia threading:** Dispatches world time, weather, gamerules, and entity tasks through Folia region, global, and entity schedulers
- **Player feedback:** Boss bar countdown, sleeper-filtered action bar, custom progress bar, titles, and sounds
- **Eligible player filters:** Built-in AFK timer, EssentialsX and CMI AFK checks, spectator/flying/creative filters, disabled game modes, disabled worlds, and `onlysleep.exempt`
- **Gamerule sync:** Manages `playersSleepingPercentage` in active worlds when `manage-gamerule` is enabled
- **PlaceholderAPI:** Registers 19 placeholders when PlaceholderAPI is installed
- **Update checker & metrics:** Checks Modrinth and DemonZ on startup and operator join, plus opt-out bStats metrics (`ID: 31415`)

---

## Installation

1. Download `Onlysleep-1.5.1.jar`.
2. Move it into your server `plugins/` folder.
3. Start the server, then adjust `plugins/Onlysleep/config.yml` or `plugins/Onlysleep/messages.yml` if needed.
4. Run `/onlysleep reload` to apply changes in game.

---

## Commands

**Aliases:** `/os`, `/sleep`

| Command | Description | Permission |
|---------|-------------|------------|
| `/onlysleep` / `/onlysleep help` | Show help menu | `onlysleep.command` |
| `/onlysleep info` | Show plugin version and project links | `onlysleep.info` |
| `/onlysleep status` | Show live per-world counts, timers, and settings | `onlysleep.status` |
| `/onlysleep reload` | Reload config and message files | `onlysleep.reload` |
| `/onlysleep update` | Check Modrinth and DemonZ for updates | `onlysleep.update` |
| `/onlysleep skip [world]` | Force-skip night or storm | `onlysleep.skip` |
| `/onlysleep set <option> <value>` | Save a setting in game | `onlysleep.config` |
| `/onlysleep get <option>` | Read a setting value | `onlysleep.status` |
| `/onlysleep toggle <option>` | Flip a boolean setting | `onlysleep.config` |
| `/onlysleep world <enable\|disable\|list> [world]` | Manage disabled worlds | `onlysleep.world` |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | Manage excluded game modes | `onlysleep.gamemode` |
| `/onlysleep dump [paste]` | Create a diagnostic dump (or upload with `paste`) | `onlysleep.dump` |

---

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `onlysleep.*` | OP | Grants admin permissions (`onlysleep.exempt` excluded) |
| `onlysleep.command` | Everyone | Access `/onlysleep` and `/onlysleep help` |
| `onlysleep.info` | OP | View plugin info |
| `onlysleep.reload` | OP | Reload config files |
| `onlysleep.status` | OP | View status and run `/onlysleep get` |
| `onlysleep.exempt` | None | Exclude a player from sleep math |
| `onlysleep.update` | OP | Run `/onlysleep update` and receive join update alerts |
| `onlysleep.config` | OP | Edit settings with `set` and `toggle` |
| `onlysleep.world` | OP | Enable or disable worlds |
| `onlysleep.gamemode` | OP | Exclude or restore game modes |
| `onlysleep.dump` | OP | Generate diagnostic dumps |
| `onlysleep.skip` | OP | Force-skip night or storm |
| `onlysleep.admin` | OP | Alias granting every admin permission node |

---

## Configuration

The default configuration works out of the box. Main options in `plugins/Onlysleep/config.yml`:

- `sleep-percentage`: `0` skips with one sleeper, `50` requires half of eligible players, and `100` requires all eligible players.
- `skip-type`: `instant`, `speed`, or `gradual` (paired with `gradual-skip-speed-ticks`).
- `per-world-sleep`: `true` keeps world tracking separate; `false` counts online players across worlds.
- `skip-cooldown-seconds`: Wait time in seconds after a completed skip in that world (`0` disables cooldowns).

Full option names are included in `plugins/Onlysleep/config.yml` and `plugins/Onlysleep/messages.yml`.

---

## PlaceholderAPI

When PlaceholderAPI is installed, Onlysleep exposes 19 placeholders:

| Placeholder | Description |
|-------------|-------------|
| `%onlysleep_sleeping%` | Sleeping count in the player's world |
| `%onlysleep_required%` | Required sleepers in the player's world |
| `%onlysleep_percentage%` | Configured sleep percentage |
| `%onlysleep_total%` | Total eligible players in the player's world |
| `%onlysleep_progress%` | Percentage of required sleepers reached (`0`-`100`) |
| `%onlysleep_progress_bar%` | Formatted progress bar |
| `%onlysleep_sleeping_names%` | Comma-separated sleeping player names |
| `%onlysleep_status%` | Player state (`Sleeping`, `AFK`, or `Awake`) |
| `%onlysleep_is_sleeping%` | `true` or `false` |
| `%onlysleep_is_night%` | `true` or `false` based on world time |
| `%onlysleep_is_sleepable%` | `true` or `false` during night or storm |
| `%onlysleep_skipping%` | `true` or `false` when a skip is pending |
| `%onlysleep_enabled%` | `true` or `false` if sleep is enabled in the world |
| `%onlysleep_afk%` | `true` or `false` based on AFK state |
| `%onlysleep_version%` | Installed plugin version |
| `%onlysleep_platform%` | Detected platform (`Folia`, `Paper`, `Spigot`, or `Bukkit`) |
| `%onlysleep_world_sleeping_<world>%` | Sleeping count in a named world |
| `%onlysleep_world_required_<world>%` | Required count in a named world |
| `%onlysleep_world_total_<world>%` | Total eligible players in a named world |

---

## bStats

[![bStats](https://bstats.org/signatures/bukkit/OnlySleep.svg)](https://bstats.org/plugin/bukkit/OnlySleep/31415)

Onlysleep sends anonymous plugin metrics via bStats (`ID: 31415`). Opt out anytime in `plugins/bStats/config.yml`.

---

## Sponsored By

[![Nexeu Hosting](https://whodoesntloveavatars.s3.fra.databucket.eu/assets/promo.png)](https://nexeu.zip)

Server hosting for this project is sponsored by [Nexeu Hosting](https://nexeu.zip).

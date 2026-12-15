![Onlysleep](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth-page.png)

# Onlysleep

**One player sleeps. Everyone wakes up.**

Onlysleep lets your server pass the night as soon as one player enters a bed. Keep the default single-sleeper rule or set any percentage from `0` to `100`. Sleep tracking runs per world, so a bed in one dimension does not trigger a skip in another.

---

## Supported Platforms

Onlysleep `1.5.1` targets **Java 25 or newer** on recent server releases. Minecraft `1.21.x` and older versions are not supported on the `1.5.x` release line.

| Loader / Platform | Artifact | Minecraft Versions | Dependencies |
|-------------------|----------|--------------------|--------------|
| Paper, Folia, Purpur, Spigot, Bukkit | `Onlysleep-1.5.1.jar` | `26.1.2` - `26.4` | Standalone (PlaceholderAPI, EssentialsX, CMI optional) |
| Fabric (server-side) | `Onlysleep-Fabric-1.5.1.jar` | `26.4` | Fabric Loader `>=0.20.0`, Fabric API (`0.169.4+26.4`) |

---

![Features](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/features-heading.png)

### Core Features (Paper, Folia, Spigot, Fabric)

- **Configurable threshold**: One-player sleep by default (`sleep-percentage: 0`), or any custom ratio up to `100%`
- **Per-world counting**: Tracks eligible sleepers, delays, and cooldowns per world (`per-world-sleep`)
- **Transition modes**: Choose `instant`, `speed`, or `gradual` night skips with configurable delays and `skip-cooldown-seconds`
- **Weather controls**: Clear rain (`clear-weather`) and thunder (`clear-thunder`) on separate toggles
- **Player feedback**: Boss bar, action bar (with `sleeper-only` filter), custom progress bar, titles, and sound cues
- **Eligible player filters**: Exclude AFK players (`afk-detection`), spectators, flying players, creative players, disabled game modes, disabled worlds, and `onlysleep.exempt` holders
- **Vanilla gamerule sync**: Manages `playersSleepingPercentage` in enabled worlds when `manage-gamerule` is active
- **In-game management**: Change options, skip nights or storms, inspect status, and create diagnostic dumps from chat or console
- **Update checker**: Async update checks against Modrinth and DemonZ filtered by platform and Minecraft version

### Paper, Folia, and Spigot Extras

- **Folia threading**: Routes world time, weather, gamerules, and entity tasks through Folia region, global, and entity schedulers
- **PlaceholderAPI**: Registers 19 placeholders when PlaceholderAPI is present
- **AFK plugin hooks**: Reads AFK status from EssentialsX and CMI in addition to the built-in tracker
- **bStats metrics**: Opt-out anonymous plugin telemetry (`ID: 31415`)

### Fabric Notes

- Runs server-side (`Onlysleep-Fabric-1.5.1.jar` skips client startup)
- Bundles `fabric-permissions-api` `0.7.2` for LuckPerms compatibility with vanilla OP level `2` fallback
- Stores settings in `config/onlysleep/config.json` and `config/onlysleep/messages.json`
- Excludes PlaceholderAPI, EssentialsX/CMI hooks, bStats, and Folia

---

![Installation](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/installation-heading.png)

![Installation Steps](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/installation-steps.png)

### Paper / Folia / Purpur / Spigot

1. Confirm your server runs **Java 25+** and Minecraft **`26.1.2` - `26.4`**.
2. Drop `Onlysleep-1.5.1.jar` into `plugins/`.
3. Restart the server and edit `plugins/Onlysleep/config.yml` or `plugins/Onlysleep/messages.yml` if needed.
4. Run `/onlysleep reload` to apply edits live.

### Fabric

1. Confirm your server runs **Java 25+**, Minecraft **`26.4`**, Fabric Loader `>=0.20.0`, and Fabric API `0.169.4+26.4`.
2. Drop `Onlysleep-Fabric-1.5.1.jar` into `mods/`.
3. Start the server and edit `config/onlysleep/config.json` or `config/onlysleep/messages.json` if needed.
4. Run `/onlysleep reload` to apply edits live.

---

![Commands](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/commands-heading.png)

![Commands Preview](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/commands-preview.png)

**Aliases:** `/os`, `/sleep`

| Command | Description | Permission |
|---------|-------------|------------|
| `/onlysleep` / `/onlysleep help` | Show help menu | `onlysleep.command` |
| `/onlysleep info` | Show plugin or mod info | `onlysleep.info` |
| `/onlysleep status` | View live per-world counts, timers, and settings | `onlysleep.status` |
| `/onlysleep reload` | Reload config and messages | `onlysleep.reload` |
| `/onlysleep update` | Check Modrinth and DemonZ for updates | `onlysleep.update` |
| `/onlysleep skip [world]` | Force-skip the night or clear storms | `onlysleep.skip` |
| `/onlysleep set <option> <value>` | Update and save a setting | `onlysleep.config` |
| `/onlysleep get <option>` | Print a setting value | `onlysleep.status` |
| `/onlysleep toggle <option>` | Flip a boolean setting | `onlysleep.config` |
| `/onlysleep world <enable\|disable\|list> [world]` | Manage disabled worlds | `onlysleep.world` |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | Manage excluded game modes | `onlysleep.gamemode` |
| `/onlysleep dump [paste]` | Save diagnostics (or upload with `paste`) | `onlysleep.dump` |

---

![Permissions](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/permissions-heading.png)

| Permission | Default | Description |
|------------|---------|-------------|
| `onlysleep.*` | OP | Grants admin permissions (`onlysleep.exempt` excluded) |
| `onlysleep.command` | Everyone | Access `/onlysleep` and `/onlysleep help` |
| `onlysleep.info` | OP | View version and link overview |
| `onlysleep.reload` | OP | Reload config and message files |
| `onlysleep.status` | OP | View `/onlysleep status` and `/onlysleep get` |
| `onlysleep.exempt` | None | Exclude a player from sleep math |
| `onlysleep.update` | OP | Run `/onlysleep update` and receive join update notices |
| `onlysleep.config` | OP | Change settings via `set` and `toggle` |
| `onlysleep.world` | OP | Enable or disable worlds |
| `onlysleep.gamemode` | OP | Exclude or restore game modes |
| `onlysleep.dump` | OP | Generate diagnostic dumps |
| `onlysleep.skip` | OP | Force-skip the night or storm |
| `onlysleep.admin` | OP | Grant every admin permission node |

---

![Configuration](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/config-preview.png)

Key settings work the same on both Paper (`config.yml`) and Fabric (`config.json`):

- `sleep-percentage`: `0` skips when one player sleeps, `50` requires half of eligible players, and `100` requires all eligible players.
- `skip-type`: Pick `instant`, `speed`, or `gradual` (controlled by `gradual-skip-speed-ticks`).
- `per-world-sleep`: Keep `true` for separate world tracking, or set `false` to count across all worlds.
- `skip-cooldown-seconds`: Set a wait window after each completed skip in a world (`0` disables cooldowns).

Full option names and comments are included in `plugins/Onlysleep/config.yml`, `plugins/Onlysleep/messages.yml`, and `config/onlysleep/config.json`.

---

![PlaceholderAPI](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/placeholders-heading.png)

![PlaceholderAPI Preview](https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/modrinth/placeholders-preview.png)

Paper, Folia, and Spigot servers with PlaceholderAPI get 19 placeholders:

| Placeholder | Description |
|-------------|-------------|
| `%onlysleep_sleeping%` | Sleeping count in the player's world |
| `%onlysleep_required%` | Required sleepers in the player's world |
| `%onlysleep_percentage%` | Configured sleep percentage |
| `%onlysleep_total%` | Total eligible players in the player's world |
| `%onlysleep_progress%` | Percentage of required sleepers reached (`0`-`100`) |
| `%onlysleep_progress_bar%` | Formatted progress bar |
| `%onlysleep_sleeping_names%` | Comma-separated sleeping player names |
| `%onlysleep_status%` | Player status (`Sleeping`, `AFK`, or `Awake`) |
| `%onlysleep_is_sleeping%` | `true` or `false` |
| `%onlysleep_is_night%` | `true` or `false` based on world time |
| `%onlysleep_is_sleepable%` | `true` or `false` during night or storm |
| `%onlysleep_skipping%` | `true` or `false` when a skip is active |
| `%onlysleep_enabled%` | `true` or `false` if sleeping is active in the world |
| `%onlysleep_afk%` | `true` or `false` based on AFK state |
| `%onlysleep_version%` | Installed plugin version |
| `%onlysleep_platform%` | Detected platform (`Folia`, `Paper`, `Spigot`, or `Bukkit`) |
| `%onlysleep_world_sleeping_<world>%` | Sleeping count in a named world |
| `%onlysleep_world_required_<world>%` | Required count in a named world |
| `%onlysleep_world_total_<world>%` | Total eligible players in a named world |

---

## bStats (Paper / Folia / Spigot)

[![bStats](https://bstats.org/signatures/bukkit/OnlySleep.svg)](https://bstats.org/plugin/bukkit/OnlySleep/31415)

Paper, Folia, and Spigot builds send anonymous usage data through bStats (`ID: 31415`). Disable telemetry in `plugins/bStats/config.yml`.

---

## Sponsored By

[![Nexeu Hosting](https://whodoesntloveavatars.s3.fra.databucket.eu/assets/promo.png)](https://nexeu.zip)

Server hosting for this project is sponsored by [Nexeu Hosting](https://nexeu.zip).

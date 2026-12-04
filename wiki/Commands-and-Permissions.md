# Commands & Permissions

## Commands

### `/onlysleep help`

Shows the help page with available commands.

- **Usage:** `/onlysleep help`
- **Permission:** `onlysleep.command` (default: everyone)
- **Aliases:** `/os help`, `/sleep help`

**Output:**
```
=== Onlysleep Commands ===
/onlysleep reload - Reload configuration
/onlysleep info - Show plugin information
/onlysleep status - Show plugin status
/onlysleep update - Check for updates
/onlysleep set <option> <value> - Change config in-game
/onlysleep get <option> - View config value
/onlysleep toggle <option> - Toggle boolean option
/onlysleep world <enable|disable|list> [world] - Manage disabled worlds
/onlysleep gamemode <enable|disable|list> [type] - Manage disabled gamemodes
/onlysleep dump [paste] - Create debug dump (add paste to upload)
/onlysleep skip [world] - Force skip night
/onlysleep help - Show this help
========================
```

### `/onlysleep info`

Displays plugin version information and current settings.

- **Usage:** `/onlysleep info`
- **Permission:** `onlysleep.info` (default: OP)
- **Aliases:** `/os info`, `/sleep info`

**Output:**
```
=== Onlysleep v1.5.0 ===
Version: 1.5.0
Author: Demonz Development
Status: Enabled
Sleep Required: 0%
Platform: Paper
--- Links ---
» Modrinth: https://modrinth.com/plugin/onlysleep
» GitHub: https://github.com/DemonZ-Development/Onlysleep
» Website: https://demonz.org
» Discord: https://discord.gg/qkvkEaPryF
============================
```

### `/onlysleep status`

Shows detailed plugin status including platform, version, major settings, and live world sleep counts.

- **Usage:** `/onlysleep status`
- **Permission:** `onlysleep.status` (default: OP)
- **Aliases:** `/os status`, `/sleep status`

**Output:**
```
=== Onlysleep Status ===
Platform: Paper
Minecraft: 26.3
Version: 1.5.0
Sleep %: 0%
Per-World: Yes
Boss Bar: Enabled
Skip Type: instant
AFK Timeout: 300s
Skip Cooldown: Disabled
--- World: world ---
world: 0/1 (Eligible: 2) [Night]
========================
```

### `/onlysleep reload`

Reloads the plugin configuration from disk without restarting the server.

- **Usage:** `/onlysleep reload`
- **Permission:** `onlysleep.reload` (default: OP)
- **Aliases:** `/os reload`, `/sleep reload`

This reloads:
- `config.yml` — All sleep, weather, UI, and sound settings
- `messages.yml` — All customizable messages
- AFK tracker — Re-initialized with updated timeout (if enabled)
- Offline player tracker — Re-initialized based on updated config (if enabled)

**Output on success:**
```
Configuration reloaded successfully!
```

**Output on failure:**
```
Failed to reload configuration. Check console for errors.
```

### Configuration and diagnostics

| Command | Permission | Purpose |
| --- | --- | --- |
| `/onlysleep update` | `onlysleep.update` | Check for a newer release |
| `/onlysleep skip [world]` | `onlysleep.skip` | Force-skip the night or storm |
| `/onlysleep set <option> <value>` | `onlysleep.config` | Change and persist a setting |
| `/onlysleep get <option>` | `onlysleep.status` | Read a setting |
| `/onlysleep toggle <option>` | `onlysleep.config` | Toggle a boolean setting |
| `/onlysleep world <enable\|disable\|list> [world]` | `onlysleep.world` | Manage disabled worlds |
| `/onlysleep gamemode <enable\|disable\|list> [type]` | `onlysleep.gamemode` | Manage disabled game modes |
| `/onlysleep dump [paste]` | `onlysleep.dump` | Create or optionally upload a diagnostic dump |

---

## Tab Completion

The `/onlysleep` command includes tab completion support. Typing `/onlysleep ` and pressing Tab will show available subcommands:

```
/onlysleep <reload|info|status|help|update|skip|set|get|toggle|world|gamemode|dump>
```

---

## Permissions

### Permission Tree

```
onlysleep.* (OP)
├── onlysleep.command (Everyone)
├── onlysleep.info (OP)
├── onlysleep.reload (OP)
├── onlysleep.status (OP)
├── onlysleep.update (OP)
├── onlysleep.config (OP)
├── onlysleep.world (OP)
├── onlysleep.gamemode (OP)
├── onlysleep.dump (OP)
├── onlysleep.skip (OP)
└── onlysleep.admin (OP alias)

onlysleep.exempt (None - operators sleep by default)
```

### Permission Reference

| Permission | Default | Description |
|------------|---------|-------------|
| `onlysleep.*` | OP | Grants all administrative permissions; intentionally does not grant `onlysleep.exempt` |
| `onlysleep.command` | **Everyone** | Opens `/onlysleep` and its help; protected subcommands keep their own permissions |
| `onlysleep.info` | OP | Allows using `/onlysleep info` |
| `onlysleep.reload` | OP | Allows using `/onlysleep reload` to reload the configuration |
| `onlysleep.status` | OP | Allows using `/onlysleep status` to view detailed plugin status |
| `onlysleep.exempt` | None | Exempts the player from sleep calculations entirely (operators sleep by default) |
| `onlysleep.update` | OP | Receives update notifications when a new version is available |
| `onlysleep.config` | OP | Allows in-game config changes |
| `onlysleep.world` | OP | Allows disabled-world management |
| `onlysleep.gamemode` | OP | Allows disabled-game-mode management |
| `onlysleep.dump` | OP | Allows diagnostic dump creation |
| `onlysleep.skip` | OP | Allows force-skipping the night or storm |
| `onlysleep.admin` | OP | Grants every admin permission above |

---

## Permission Details

### `onlysleep.exempt`

Players with this permission are completely excluded from sleep mechanics:

- They are **not counted** in the total eligible player count
- They **cannot** contribute to skipping the night by sleeping
- They are **not shown** boss bars during night skip
- They do **not** receive sleep-related messages

This is useful for:
- Staff members who should not affect sleep mechanics
- Players in creative mode on creative/survival hybrid servers
- Special players who should be ignored by the system

### `onlysleep.update`

Players with this permission receive a direct message when Onlysleep detects a new version is available on startup:

```
✨ A new version is available: 1.5.1 (Current: 1.5.0)
» Download: https://modrinth.com/plugin/onlysleep | https://demonz.org/projects/onlysleep
```

---

## Permission Setup Examples

### Grant everyone access to status

```yaml
permissions:
  onlysleep.status:
    default: true
```

### Give a specific player exemption

```
/lp user Steve permission set onlysleep.exempt true
```

### Create a staff role with all permissions

```
/lp group staff permission set onlysleep.* true
```

### Allow non-ops to reload

```
/lp group admin permission set onlysleep.reload true
```

> **Note:** Permission examples above use [LuckPerms](https://luckperms.net/) syntax. Adjust for your permissions plugin.

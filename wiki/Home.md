# Onlysleep

<div align="center">

![Onlysleep](../assets/logo.png)

**One player sleeps. Everyone wakes up.**

**Paper / Folia / Purpur / Spigot / Bukkit:** `26.1.2` - `26.4` · **Fabric (server-side):** `26.4` · **Java:** `25+`

</div>

---

Onlysleep skips nights and storms when a single player enters a bed, or once a configured ratio of eligible players sleeps. World counts, delays, and cooldowns remain separate per dimension so activity in one world does not trigger a skip in another (`1.21.x` and earlier versions are unsupported from `1.5.1`).

## Features

- One-player sleep by default, or any percentage (0-100%)
- Per-world sleep (each world tracks separately)
- Weather skip: clear rain and thunder independently
- Boss bar, action bar, progress bar, and title support
- Sounds when someone starts sleeping and when night is skipped
- AFK detection (built-in, plus EssentialsX and CMI)
- Filters out spectators, creative, flying, and exempt players
- Automatic gamerule management for `playersSleepingPercentage`
- PlaceholderAPI: 19 placeholders
- Update checker and bStats (opt-out available)
- Full Folia support with regionized scheduler

## Quick Start

1. Download `Onlysleep-1.5.1.jar` (Paper/Folia/Spigot) or `Onlysleep-Fabric-1.5.1.jar` (Fabric) from [Modrinth](https://modrinth.com/plugin/onlysleep), [Hangar](https://hangar.papermc.io/DemonZ-Development/OnlySleep), [CurseForge](https://www.curseforge.com/minecraft/bukkit-plugins/onlysleep), or [GitHub Releases](https://github.com/DemonZ-Development/Onlysleep/releases).
2. Drop it into `plugins/` (Paper/Folia/Spigot) or alongside Fabric API in `mods/` (Fabric `26.4`).
3. Restart your server.
4. Edit `plugins/Onlysleep/config.yml` if you want to tweak anything.
5. Apply changes with `/onlysleep reload`.

> No dependencies required. PlaceholderAPI is optional.

## Basic Commands

| Command | Description |
|---------|-------------|
| `/onlysleep help` | Show help page |
| `/onlysleep info` | Show plugin information |
| `/onlysleep status` | Detailed status (requires `onlysleep.status`) |
| `/onlysleep reload` | Reload configuration (requires `onlysleep.reload`) |

**Aliases:** `/os`, `/sleep`

## Wiki Pages

- [Installation](Installation)
- [Configuration](Configuration)
- [Messages](Messages)
- [Commands & Permissions](Commands-and-Permissions)
- [Placeholders](Placeholders)
- [Developer API](Developer-API)
- [FAQ & Troubleshooting](FAQ)
- [Building from Source](Building)
- [Changelog](Changelog)

## bStats

This plugin uses [bStats](https://bstats.org/plugin/bukkit/OnlySleep/31415) to collect anonymous usage statistics. No personal data is collected. You can opt out in `plugins/bStats/config.yml`.

[![bStats](https://bstats.org/signatures/bukkit/OnlySleep.svg)](https://bstats.org/plugin/bukkit/OnlySleep/31415)

## Support

- [GitHub Issues](https://github.com/DemonZ-Development/Onlysleep/issues)
- [Discord](https://discord.gg/qkvkEaPryF)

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

Licensed under the [MIT License](https://github.com/DemonZ-Development/Onlysleep/blob/master/LICENSE).

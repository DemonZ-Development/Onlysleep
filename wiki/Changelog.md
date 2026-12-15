# Changelog

---

## [1.5.1] - 2026-12-16

- Added Minecraft 26.4 support on Paper/Folia and Fabric (`26.1.2` - `26.4` on Paper/Folia/Spigot, `26.4` on Fabric, Java 25+; `1.21.x` unsupported on `1.5.x`).
- Bumped Paper API, Fabric API, Fabric Loader, fabric-permissions-api, Fabric Loom, and the Gradle wrapper.
- Fixed Fabric command registration on 26.4 by moving to the vanilla `StringArgument` and server-only suggestion APIs.
- Paper status now reports `26.4` instead of `26.4.build.70`.
- Completed Folia region/global/entity scheduler routing and shutdown gamerule safety, plus Minecraft-version filtering in update checks.
- Updated brand assets, README, marketplace listings, and wiki docs.

---

## [1.5.0] - 2026-12-04

- Dual-source update checker querying both the DemonZ API (`demonz.org/api`) and Modrinth, plus update-on-join notifications for `onlysleep.update` admins.
- Added `/onlysleep skip [world]` (`onlysleep.skip`) and live per-world sleep telemetry in `/onlysleep status` across Paper and Fabric.
- Added optional `skip-cooldown-seconds`, `ui.action-bar.sleeper-only`, `OnlysleepFabricAPI` message/Discord helper parity, and `WinterEasterEgg` for December holidays.
- Shared `VersionComparator`, `ModrinthUpdater`, `PasteUploader`, `SleepMath`, `LegacyCodes`, and `HolidayRunner` helpers in `common/` across Paper and Fabric.
- Fixed `/onlysleep get` and `/onlysleep toggle` for `countafk`, `excludeafk`, `resetweather`, `resetthunder`, and `afktime` aliases.
- Fixed `/onlysleep update` failure reporting, `update.available-links` parity, and `/onlysleep world disable` cancelling active skips.
- Wired `help.*` and `command.*` message keys, cleaned up unused keys/fields/methods, cached CMI detection, updated startup Discord links, and synced wiki/marketplace docs.

---

## [1.4.4] - 2026-10-18

- Fixed ReDoS-prone regular expressions in version and diagnostic paste parsing.
- Replaced deprecated Bukkit methods with Adventure and PluginMeta equivalents across Paper.
- Replaced deprecated `org.bukkit.ChatColor` with a dedicated `LegacyText` helper.
- Fixed creative-mode sleep count calculation on Fabric.
- Fixed double percentage symbol formatting in `/onlysleep status`.
- Moved diagnostic dump uploads to an asynchronous thread.
- Added underscore support in Fabric config keys and improved percentage value parsing.
- Enforced `Locale.ROOT` across commands and parsers on both platforms.
- Modularized sleep lifecycle, command handlers, and configuration management across Paper and Fabric.
- Update checks now link to https://demonz.org/projects/onlysleep alongside Modrinth.
- Coloured countdown display for the Halloween Easter egg.

---

## [1.4.3] - 2026-10-05

- Added an Halloween Easter egg

---

## [1.4.2] - 2026-09-20
 
- update to minecraft 26.3 on paper and fabric
- handle fabric clock manager changes in 26.3
- bump dependencies, metadata, and ci workflows
 
 ---

## [1.4.1] - 2026-08-30

- Fabric API events are now dispatched and cancellable as documented.
- Fixed Paper/Folia world and game-mode list commands and command help placeholders.
- Added safe validation for in-game numeric config changes.
- Fixed the `onlysleep.admin` alias, dedicated world/game-mode permissions, API shutdown state, security policy, and runtime-only release assets.

## [1.4.0] - 2026-08-29

- Added in-game configuration, world, game-mode, and dump commands.
- Added Paper/Folia and Fabric developer APIs and sleep lifecycle events.
- Added Fabric 26.2 support and made one-player sleep the default.
- Fixed cancellation of gradual and speed transitions when sleepers leave.

---

## [1.3.0] - 2026-07-12

This release makes advertised features work, hardens Folia thread safety, fixes gradual skipping, and closes reload and memory leaks.

### Added

- **Automatic gamerule management**: enabled worlds temporarily use `playersSleepingPercentage: 101`, with their original values restored when management stops, the world unloads, or the plugin disables.
- **World sleep sounds**: configurable sounds now play on bed entry, weather clearing, and completed night skips.

### Changed

- The release JAR now compiles against Paper 1.20.4 with Java 21 bytecode, while CI compiles and tests every available Paper API target through Paper 26.2 alpha.
- Rain and thunder clearing can be configured independently.
- Disabled gamemodes are excluded from both sleeping and eligible-player counts.

### Bug Fixes

- Paper 26.1 no longer crashes during startup because gamerule management uses the typed `GameRule.PLAYERS_SLEEPING_PERCENTAGE` API.
- Reloading with gamerule management disabled, or with a newly disabled world, now restores the original gamerule immediately.
- Worlds loaded after startup receive the configured override; unloading worlds are restored and removed from tracked state.
- **Boss bar no longer shows "Unknown" when the initiating sleeper logs off mid-skip**
  - The boss bar now reads from a snapshot of the initiating player's name (populated at skip-start) instead of a live `Bukkit.getPlayer(uuid)` lookup that returned `null` after logout.
- **Sleeping players no longer wake up mid-skip in gradual mode**
  - World time now stays parked at the original night value for the entire gradual animation; `setTime()` is called exactly once at the final tick to snap to morning. This prevents vanilla's wake-up threshold (`world.getTime() > 23458`) from being crossed mid-animation.
- Reloads no longer duplicate AFK or offline-player listeners, and the offline-player cache resets correctly.
- Update notifications and offline-player discovery now use the global scheduler instead of making off-thread Bukkit calls.
- Skip and weather messages are scoped to the world that skipped instead of broadcasting server-wide.
- AFK sleepers are deduplicated against the authoritative sleeping-player set.

### Technical Improvements

- SleepManager state uses concurrent collections for Folia safety.
- Shared night-time bounds are reused by listeners and PlaceholderAPI.
- Sleeping-player views are unmodifiable for safe iteration.

## [1.0.0] - 2025-06-01

### Major Changes
- **Complete rewrite** with modular package structure
- **Folia support** — Full compatibility with Folia's regionized scheduler
- **bStats integration** — Anonymous usage statistics (ID: 31415)
- **Platform detection** — Auto-detects Bukkit, Spigot, Paper, Folia

### New Features
- **One-Player Sleep** — Default mode, or configure any percentage
- **Custom skip types** — Support for `instant`, `speed`, and `gradual` night skips
- **Per-World Sleep** — Per-world or global sleep counting
- **Weather Skip** — Automatically clear storms and thunderstorms
- **Title/subtitle support** — Configurable titles when night is skipped
- **Sound system** — Fully configurable sounds for skip events
- **Visual Feedback** — Boss bar, action bar, progress bar, and title support
- **AFK detection** — EssentialsX and CMI integration
- **Disabled worlds** — Per-world sleep disabling
- **Advanced player filtering** — Creative mode, flying, spectator, and exempt controls
- **Better command system** — `/onlysleep status`, `/onlysleep update`, tab completion
- **Update checker** — Automatic update checks via Modrinth API with `/onlysleep update`
- **PlaceholderAPI** — 19+ placeholders for integrations
- **Progress bar customization** — Configurable symbols and length
- **Smart Player Filtering** — Ignores AFK, spectators, exempt players, and more

### Technical Improvements
- **SchedulerAdapter** — Folia-compatible task scheduling with fallback
- **Multi-version compatible** — Works on Minecraft 1.16.5+
- **Dedicated config package** — ConfigManager in `config` package
- **Command package** — Clean command separation
- **Listener package** — Event handling in dedicated package
- **Manager package** — Core logic separation
- **Utility classes** — PlatformAdapter, SchedulerAdapter, UpdateChecker, AfkTracker
- **bStats shading** — Proper bStats relocation to avoid conflicts
- **Resource filtering** — Dynamic version in plugin.yml

### Documentation
- Comprehensive README.md with banner image
- Modrinth description (MODRINTH.md)
- Spigot BBCode listing (SPIGOT.md)
- Hangar description (HANGAR.md)
- Full GitHub Wiki with 12 pages
- CHANGELOG.md

---

## Initial Release

- Basic one-player sleep functionality
- Configurable sleep percentage
- Per-world support
- Boss bar display
- Basic command system

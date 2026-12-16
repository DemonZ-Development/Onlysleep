[center]
[img]https://raw.githubusercontent.com/DemonZ-Development/Onlysleep/master/assets/banner.webp[/img]

[size=6][color=#00d875][b]Onlysleep[/b][/color][/size]
[size=4][i]One player sleeps. Everyone wakes up.[/i][/size][/center]

[HR]

[size=4][color=#ffaa00][b]Overview[/b][/color][/size]
Onlysleep lets players pass the night as soon as one person enters a bed. Keep single-player sleep enabled or raise the required threshold anywhere from [b]0[/b] to [b]100[/b] percent. Counts, timers, and cooldowns run per world so players sleeping in one dimension do not trigger a skip elsewhere.

[HR]

[size=4][color=#ffaa00][b]Requirements[/b][/color][/size]
[list]
[*][b]Minecraft:[/b] 26.1.2 - 26.4 (1.21.x and earlier versions are not supported from 1.5.1)
[*][b]Java:[/b] 25 or newer
[*][b]Server Software:[/b] Spigot, Paper, Folia, Purpur, or Bukkit (Onlysleep-1.5.1.jar)
[*][b]Dependencies:[/b] None required (PlaceholderAPI, EssentialsX, and CMI are optional)
[/list]

[HR]

[size=4][color=#ffaa00][b]Features[/b][/color][/size]
[list]
[*][b]Configurable Threshold:[/b] One-player sleep by default (sleep-percentage: 0), or any ratio up to 100%
[*][b]Per-World Tracking:[/b] Keep sleep counts, delays, and skip cooldowns isolated per world
[*][b]Transition Modes:[/b] Choose instant, speed, or gradual dawn transitions
[*][b]Weather Options:[/b] Clear rain and thunder with separate config keys
[*][b]Visual & Sound Cues:[/b] Boss bar countdowns, sleeper action bars, progress bars, titles, and sounds
[*][b]Player Filters:[/b] Built-in AFK timer, EssentialsX and CMI checks, spectator/flying/creative filters, excluded game modes, disabled worlds, and onlysleep.exempt
[*][b]Gamerule Sync:[/b] Manages playersSleepingPercentage when manage-gamerule is active
[*][b]Folia Support:[/b] Dispatches world time, weather, gamerules, and entities across Folia region, global, and entity schedulers
[*][b]PlaceholderAPI:[/b] Registers 19 placeholders (%onlysleep_status% reports Sleeping, AFK, or Awake)
[*][b]Update Checker & Metrics:[/b] Queries Modrinth and DemonZ for updates plus opt-out bStats metrics (ID: 31415)
[/list]

[HR]

[size=4][color=#ffaa00][b]Installation[/b][/color][/size]
[list=1]
[*]Download [b]Onlysleep-1.5.1.jar[/b].
[*]Drop the file into your server [b]plugins/[/b] folder.
[*]Start your server so [b]plugins/Onlysleep/config.yml[/b] and [b]messages.yml[/b] generate.
[*]Edit config settings if needed and run [b]/onlysleep reload[/b].
[/list]

[HR]

[size=4][color=#ffaa00][b]Commands[/b][/color][/size]
[list]
[*][b]/onlysleep[/b] / [b]/onlysleep help[/b]: Show help page ([i]onlysleep.command[/i])
[*][b]/onlysleep info[/b]: Show version and links ([i]onlysleep.info[/i])
[*][b]/onlysleep status[/b]: View live world sleep counts and config ([i]onlysleep.status[/i])
[*][b]/onlysleep reload[/b]: Reload config and message files ([i]onlysleep.reload[/i])
[*][b]/onlysleep update[/b]: Check Modrinth and DemonZ for updates ([i]onlysleep.update[/i])
[*][b]/onlysleep skip [world][/b]: Force-skip night or storm ([i]onlysleep.skip[/i])
[*][b]/onlysleep set <option> <value>[/b]: Update and save a setting ([i]onlysleep.config[/i])
[*][b]/onlysleep get <option>[/b]: Read a setting value ([i]onlysleep.status[/i])
[*][b]/onlysleep toggle <option>[/b]: Flip a boolean setting ([i]onlysleep.config[/i])
[*][b]/onlysleep world <enable|disable|list> [world][/b]: Manage disabled worlds ([i]onlysleep.world[/i])
[*][b]/onlysleep gamemode <enable|disable|list> [type][/b]: Manage excluded game modes ([i]onlysleep.gamemode[/i])
[*][b]/onlysleep dump [paste][/b]: Create a local diagnostic dump or upload with paste ([i]onlysleep.dump[/i])
[*][b]Aliases:[/b] /os, /sleep
[/list]

[HR]

[size=4][color=#ffaa00][b]Permissions[/b][/color][/size]
[list]
[*][b]onlysleep.*[/b] (OP): Grants admin permissions (onlysleep.exempt excluded)
[*][b]onlysleep.command[/b] (Everyone): Access /onlysleep and /onlysleep help
[*][b]onlysleep.info[/b] (OP): View plugin info
[*][b]onlysleep.reload[/b] (OP): Reload config files
[*][b]onlysleep.status[/b] (OP): View status and run /onlysleep get
[*][b]onlysleep.exempt[/b] (None): Exclude a player from sleep math
[*][b]onlysleep.update[/b] (OP): Run /onlysleep update and receive join update notices
[*][b]onlysleep.config[/b] (OP): Edit settings in game
[*][b]onlysleep.world[/b] (OP): Manage disabled worlds
[*][b]onlysleep.gamemode[/b] (OP): Manage excluded game modes
[*][b]onlysleep.dump[/b] (OP): Generate diagnostic dumps
[*][b]onlysleep.skip[/b] (OP): Force-skip night or storm
[*][b]onlysleep.admin[/b] (OP): Alias granting every admin permission node
[/list]

[HR]

[size=4][color=#ffaa00][b]Configuration[/b][/color][/size]
Main options in [b]plugins/Onlysleep/config.yml[/b]:
[list]
[*][b]sleep-percentage[/b]: [b]0[/b] skips with one player, [b]50[/b] requires half, and [b]100[/b] requires all eligible players
[*][b]skip-type[/b]: instant, speed, or gradual
[*][b]per-world-sleep[/b]: Keep world tracking separate ([b]true[/b]) or share counts across worlds ([b]false[/b])
[*][b]skip-cooldown-seconds[/b]: Cooldown in seconds between completed skips per world ([b]0[/b] disables cooldowns)
[/list]

[HR]

[size=4][color=#ffaa00][b]bStats[/b][/color][/size]
[img]https://bstats.org/signatures/bukkit/OnlySleep.svg[/img]

[HR]

[center][size=4][color=#ffaa00][b]Sponsored By[/b][/color][/size]
[url='https://nexeu.zip'][img]https://whodoesntloveavatars.s3.fra.databucket.eu/assets/promo.png[/img][/url]
[size=3]Server hosting for this project is sponsored by [url='https://nexeu.zip'][b]Nexeu Hosting[/b][/url].[/size][/center]

[HR]

[center][size=2][color=#888888]Demonz Development | [email]demonzdevelopment@gmail.com[/email][/color][/size][/center]

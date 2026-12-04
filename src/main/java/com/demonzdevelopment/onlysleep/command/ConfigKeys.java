package com.demonzdevelopment.onlysleep.command;

import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

final class ConfigKeys {

    static final List<String> SET_KEYS = Arrays.asList(
        "percentage", "sleep-percentage",
        "skiptype", "skip-type",
        "perworld", "per-world-sleep",
        "skipdelay", "skip-delay-ticks",
        "morningtime", "morning-time",
        "resettime", "reset-time",
        "gradualspeed", "gradual-skip-speed-ticks",
        "clearweather", "clear-weather",
        "clearthunder", "clear-thunder",
        "resetweather", "reset-weather",
        "resetthunder", "reset-thunder",
        "bossbar", "actionbar", "sleeperonly", "progressbar", "title", "sounds",
        "managegamerule", "manage-gamerule",
        "afktime", "countafk", "excludeafk",
        "cooldown", "skip-cooldown-seconds"
    );

    static final List<String> TOGGLE_KEYS = Arrays.asList(
        "perworld", "per-world-sleep",
        "resettime", "reset-time",
        "clearweather", "clear-weather",
        "clearthunder", "clear-thunder",
        "resetweather", "reset-weather",
        "resetthunder", "reset-thunder",
        "bossbar", "actionbar", "sleeperonly", "progressbar", "title", "sounds",
        "managegamerule", "manage-gamerule",
        "countafk", "count-afk-as-sleeping",
        "excludeafk", "exclude-afk-from-total"
    );

    private ConfigKeys() {
    }

    static boolean hasConfigPermission(CommandSender sender) {
        return sender.hasPermission("onlysleep.config") || sender.hasPermission("onlysleep.reload") || sender.hasPermission("onlysleep.admin");
    }

    static List<String> suggestSetKeys(String current) {
        return SET_KEYS.stream().filter(s -> s.startsWith(current)).collect(Collectors.toList());
    }

    static List<String> suggestToggleKeys(String current) {
        return TOGGLE_KEYS.stream().filter(s -> s.startsWith(current)).collect(Collectors.toList());
    }

    static List<String> suggestSetValues(String key, String current) {
        switch (key) {
            case "skiptype": case "skip-type": case "skip_type":
                return filter(List.of("instant", "gradual", "speed"), current);
            case "perworld": case "per-world": case "per-world-sleep": case "per_world_sleep":
            case "resettime": case "reset-time": case "reset_time":
            case "clearweather": case "clear-weather":
            case "clearthunder": case "clear-thunder":
            case "resetweather": case "reset-weather":
            case "resetthunder": case "reset-thunder":
            case "bossbar": case "boss-bar": case "ui.boss-bar.enabled":
            case "actionbar": case "action-bar": case "ui.action-bar.enabled":
            case "sleeperonly": case "actionbar-sleeper-only": case "ui.action-bar.sleeper-only":
            case "progressbar": case "progress-bar": case "ui.progress-bar.enabled":
            case "title": case "ui.title.enabled":
            case "sounds": case "sounds.enabled":
            case "managegamerule": case "manage-gamerule": case "manage_gamerule":
            case "countafk": case "count-afk-as-sleeping":
            case "excludeafk": case "exclude-afk-from-total":
                return filter(List.of("true", "false"), current);
            case "percentage": case "sleep-percentage": case "sleep_percentage":
                return filter(List.of("0", "25", "50", "75", "100"), current);
            case "afktime": case "afk-time": case "afk-detection.time-seconds":
            case "cooldown": case "skipcooldown": case "skip-cooldown-seconds":
            case "skipdelay": case "skip-delay": case "skip-delay-ticks": case "skip_delay_ticks":
            case "morningtime": case "morning-time": case "morning_time":
            case "gradualspeed": case "gradual-speed": case "gradual-skip-speed-ticks": case "gradual_skip_speed_ticks":
                return filter(List.of("0", "30", "60", "100", "1000"), current);
            default:
                return List.of();
        }
    }

    private static List<String> filter(List<String> values, String current) {
        return values.stream().filter(s -> s.startsWith(current)).collect(Collectors.toList());
    }
}

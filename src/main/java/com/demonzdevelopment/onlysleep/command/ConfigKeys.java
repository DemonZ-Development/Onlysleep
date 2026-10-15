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
        "bossbar", "actionbar", "progressbar", "title", "sounds",
        "managegamerule", "manage-gamerule",
        "afktime", "countafk", "excludeafk"
    );

    static final List<String> TOGGLE_KEYS = Arrays.asList(
        "perworld", "per-world-sleep",
        "resettime", "reset-time",
        "clearweather", "clear-weather",
        "clearthunder", "clear-thunder",
        "resetweather", "reset-weather",
        "resetthunder", "reset-thunder",
        "bossbar", "actionbar", "progressbar", "title", "sounds",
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
            case "skiptype": case "skip-type":
                return filter(List.of("instant", "gradual", "speed"), current);
            case "perworld": case "per-world-sleep":
            case "resettime": case "reset-time":
            case "clearweather": case "clear-weather":
            case "clearthunder": case "clear-thunder":
            case "resetweather": case "reset-weather":
            case "resetthunder": case "reset-thunder":
            case "bossbar": case "actionbar": case "progressbar": case "title": case "sounds":
            case "managegamerule": case "manage-gamerule":
            case "countafk": case "excludeafk":
                return filter(List.of("true", "false"), current);
            case "percentage": case "sleep-percentage":
                return filter(List.of("0", "25", "50", "75", "100"), current);
            default:
                if (key.equals("afktime") || key.equals("skipdelay") || key.equals("morningtime") || key.equals("gradualspeed")) {
                    return filter(List.of("0", "30", "60", "100", "1000"), current);
                }
                return List.of();
        }
    }

    private static List<String> filter(List<String> values, String current) {
        return values.stream().filter(s -> s.startsWith(current)).collect(Collectors.toList());
    }
}

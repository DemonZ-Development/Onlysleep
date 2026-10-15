package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

final class CommandConfigEditor {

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

    private final Onlysleep plugin;
    private final ConfigManager configManager;

    CommandConfigEditor(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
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

    void handleSet(CommandSender sender, String[] args) {
        if (!hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep set <option> <value>");
            sender.sendMessage(ChatColor.GRAY + "Options: percentage <0-100>, skiptype <instant|gradual|speed>, perworld <true|false>, skipdelay <ticks>, morningtime <ticks>, resettime <true|false>, gradualspeed <ticks>, clearweather <true|false>, clearthunder <true|false>, bossbar <true|false>, actionbar <true|false>, progressbar <true|false>, title <true|false>, sounds <true|false>, managegamerule <true|false>");
            sender.sendMessage(ChatColor.GRAY + "Or raw path: /onlysleep set <config.path> <value>  e.g. afk-detection.time-seconds 300");
            return;
        }
        String key = args[1].toLowerCase(Locale.ROOT);
        String value = String.join(" ", Arrays.copyOfRange(args, 2, args.length));

        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
            value = value.substring(1, value.length() - 1);
        }
        try {
            boolean applied = applySet(key, value);
            if (applied) {
                plugin.getSleepManager().applyGamerules();
                Map<String, String> ph = new HashMap<>();
                ph.put("key", key);
                ph.put("value", value);
                sender.sendMessage(configManager.getMessage("command.set-success", ph));
                plugin.getLogger().info(sender.getName() + " set " + key + " = " + value);
            }
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.RED + e.getMessage());
        } catch (Exception e) {
            sender.sendMessage(ChatColor.RED + "Failed to set value: " + e.getMessage());
            plugin.getLogger().warning("Failed to set config " + key + ": " + e.getMessage());
        }
    }

    void handleGet(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.status") && !hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep get <option>");
            sender.sendMessage(ChatColor.GRAY + "Options: percentage, skiptype, perworld, skipdelay, morningtime, resettime, gradualspeed, clearweather, clearthunder, bossbar, actionbar, etc. Or raw path e.g. afk-detection.time-seconds");

            sender.sendMessage(ChatColor.YELLOW + "percentage=" + configManager.getSleepPercentage() + "%  skiptype=" + configManager.getSkipType() + "  perworld=" + configManager.isPerWorldSleep());
            return;
        }
        String key = args[1].toLowerCase(Locale.ROOT);
        String val = resolveGet(key);
        if (val == null) val = configManager.getValueAsString(key);
        if (val == null) {
            sender.sendMessage(ChatColor.RED + "Unknown option '" + key + "'");
        } else {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7" + key + " &8= &b" + val));
        }
    }

    void handleToggle(CommandSender sender, String[] args) {
        if (!hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep toggle <option>");
            sender.sendMessage(ChatColor.GRAY + "Toggleable: perworld, resettime, clearweather, clearthunder, bossbar, actionbar, progressbar, title, sounds, managegamerule, countafk, excludeafk");
            return;
        }
        String key = args[1].toLowerCase(Locale.ROOT);
        String current = resolveGet(key);
        if (current == null) {
            String raw = configManager.getValueAsString(key);
            if (raw != null && (raw.equalsIgnoreCase("true") || raw.equalsIgnoreCase("false"))) {
                boolean next = !Boolean.parseBoolean(raw);
                configManager.setValue(key, next);
                plugin.getSleepManager().applyGamerules();
                Map<String, String> ph = new HashMap<>();
                ph.put("key", key);
                ph.put("value", String.valueOf(next));
                sender.sendMessage(configManager.getMessage("command.set-success", ph));
                return;
            }
            sender.sendMessage(ChatColor.RED + "Cannot toggle '" + key + "' - not a boolean option");
            return;
        }
        if (!current.equalsIgnoreCase("true") && !current.equalsIgnoreCase("false")) {
            sender.sendMessage(ChatColor.RED + "Option '" + key + "' is not toggleable (value=" + current + ")");
            return;
        }
        boolean next = !Boolean.parseBoolean(current);
        applySet(key, String.valueOf(next));
        plugin.getSleepManager().applyGamerules();
        Map<String, String> ph = new HashMap<>();
        ph.put("key", key);
        ph.put("value", String.valueOf(next));
        sender.sendMessage(configManager.getMessage("command.set-success", ph));
    }

    private boolean applySet(String key, String value) {
        switch (key) {
            case "percentage":
            case "sleep-percentage":
            case "sleep_percentage":
                int pct;
                try { pct = Integer.parseInt(value); } catch (NumberFormatException e) { throw new IllegalArgumentException("Percentage must be 0-100"); }
                if (pct < 0 || pct > 100) throw new IllegalArgumentException("Percentage must be 0-100 (0 = one player)");
                configManager.setSleepPercentage(pct);
                return true;
            case "skiptype":
            case "skip-type":
            case "skip_type":
                if (!configManager.setSkipType(value)) throw new IllegalArgumentException("Skip type must be instant, gradual or speed");
                return true;
            case "perworld":
            case "per-world":
            case "per-world-sleep":
            case "per_world_sleep":
                configManager.setPerWorldSleep(parseBool(value));
                return true;
            case "skipdelay":
            case "skip-delay":
            case "skip-delay-ticks":
            case "skip_delay_ticks":
                configManager.setSkipDelayTicks(parseNonNegativeInt(value, "skipdelay"));
                return true;
            case "morningtime":
            case "morning-time":
            case "morning_time":
                configManager.setMorningTime(parseTime(value, "morningtime"));
                return true;
            case "resettime":
            case "reset-time":
            case "reset_time":
                configManager.setResetTime(parseBool(value));
                return true;
            case "gradualspeed":
            case "gradual-speed":
            case "gradual-skip-speed-ticks":
            case "gradual_skip_speed_ticks":
                configManager.setGradualSkipSpeedTicks(parsePositiveInt(value, "gradualspeed"));
                return true;
            case "clearweather":
            case "clear-weather":
                configManager.setClearWeather(parseBool(value));
                return true;
            case "clearthunder":
            case "clear-thunder":
                configManager.setClearThunder(parseBool(value));
                return true;
            case "resetweather":
            case "reset-weather":
                configManager.setResetWeather(parseBool(value));
                return true;
            case "resetthunder":
            case "reset-thunder":
                configManager.setResetThunder(parseBool(value));
                return true;
            case "bossbar":
            case "boss-bar":
            case "ui.boss-bar.enabled":
                configManager.setValue("ui.boss-bar.enabled", parseBool(value));
                return true;
            case "actionbar":
            case "action-bar":
            case "ui.action-bar.enabled":
                configManager.setValue("ui.action-bar.enabled", parseBool(value));
                return true;
            case "progressbar":
            case "progress-bar":
            case "ui.progress-bar.enabled":
                configManager.setValue("ui.progress-bar.enabled", parseBool(value));
                return true;
            case "title":
            case "ui.title.enabled":
                configManager.setValue("ui.title.enabled", parseBool(value));
                return true;
            case "sounds":
            case "sounds.enabled":
                configManager.setValue("sounds.enabled", parseBool(value));
                return true;
            case "managegamerule":
            case "manage-gamerule":
            case "manage_gamerule":
                configManager.setManageGamerule(parseBool(value));
                return true;
            case "afktime":
            case "afk-time":
            case "afk-detection.time-seconds":
                int afkTime = parseNonNegativeInt(value, "afktime");
                configManager.setValue("afk-detection.time-seconds", afkTime);
                AfkTracker.shutdown();
                if (afkTime > 0) AfkTracker.init(plugin);
                return true;
            case "countafk":
            case "count-afk-as-sleeping":
                configManager.setValue("count-afk-as-sleeping", parseBool(value));
                return true;
            case "excludeafk":
            case "exclude-afk-from-total":
                configManager.setValue("exclude-afk-from-total", parseBool(value));
                return true;
            default:

                String rawPath = key;

                if (!rawPath.contains(".") && !rawPath.contains("-") && !rawPath.contains("_")) {
                    throw new IllegalArgumentException("Unknown option '" + key + "'. Try /onlysleep set help");
                }

                Object inferred = inferValue(value);
                configManager.setValue(rawPath, inferred);
                return true;
        }
    }

    private String resolveGet(String key) {
        switch (key) {
            case "percentage": case "sleep-percentage": return String.valueOf(configManager.getSleepPercentage());
            case "skiptype": case "skip-type": return configManager.getSkipType();
            case "perworld": case "per-world-sleep": return String.valueOf(configManager.isPerWorldSleep());
            case "skipdelay": case "skip-delay-ticks": return String.valueOf(configManager.getSkipDelayTicks());
            case "morningtime": case "morning-time": return String.valueOf(configManager.getMorningTime());
            case "resettime": case "reset-time": return String.valueOf(configManager.isResetTime());
            case "gradualspeed": case "gradual-skip-speed-ticks": return String.valueOf(configManager.getGradualSkipSpeedTicks());
            case "clearweather": case "clear-weather": return String.valueOf(configManager.isClearWeather());
            case "clearthunder": case "clear-thunder": return String.valueOf(configManager.isClearThunder());
            case "bossbar": return String.valueOf(configManager.isShowBossBar());
            case "actionbar": return String.valueOf(configManager.isShowActionBar());
            case "progressbar": return String.valueOf(configManager.isShowProgressBar());
            case "title": return String.valueOf(configManager.isShowTitle());
            case "sounds": return String.valueOf(configManager.isPlaySounds());
            case "managegamerule": case "manage-gamerule": return String.valueOf(configManager.isManageGamerule());
            default: return null;
        }
    }

    private boolean parseBool(String v) {
        if (v.equalsIgnoreCase("true") || v.equalsIgnoreCase("yes") || v.equalsIgnoreCase("on") || v.equals("1")) return true;
        if (v.equalsIgnoreCase("false") || v.equalsIgnoreCase("no") || v.equalsIgnoreCase("off") || v.equals("0")) return false;
        throw new IllegalArgumentException("Value must be true/false");
    }
    private int parseInt(String v, String field) {
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { throw new IllegalArgumentException(field + " must be a number"); }
    }
    private int parseNonNegativeInt(String v, String field) {
        int parsed = parseInt(v, field);
        if (parsed < 0) throw new IllegalArgumentException(field + " must be 0 or greater");
        return parsed;
    }
    private int parsePositiveInt(String v, String field) {
        int parsed = parseInt(v, field);
        if (parsed <= 0) throw new IllegalArgumentException(field + " must be greater than 0");
        return parsed;
    }
    private int parseTime(String v, String field) {
        int parsed = parseInt(v, field);
        if (parsed < 0 || parsed > 23999) throw new IllegalArgumentException(field + " must be between 0 and 23999");
        return parsed;
    }
    private Object inferValue(String v) {
        if (v.equalsIgnoreCase("true") || v.equalsIgnoreCase("false")) return Boolean.parseBoolean(v);
        try { return Integer.parseInt(v); } catch (NumberFormatException ignored) {}
        try { return Double.parseDouble(v); } catch (NumberFormatException ignored) {}
        return v;
    }
}

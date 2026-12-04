package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class CommandConfigWriter {

    private final Onlysleep plugin;
    private final ConfigManager configManager;

    CommandConfigWriter(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    void handleSet(CommandSender sender, String[] args) {
        if (!ConfigKeys.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep set <option> <value>"));
            sender.sendMessage(LegacyText.colorize("&7Options: percentage <0-100>, skiptype <instant|gradual|speed>, perworld <true|false>, skipdelay <ticks>, morningtime <ticks>, resettime <true|false>, gradualspeed <ticks>, cooldown <seconds>, clearweather <true|false>, clearthunder <true|false>, bossbar <true|false>, actionbar <true|false>, sleeperonly <true|false>, progressbar <true|false>, title <true|false>, sounds <true|false>, managegamerule <true|false>"));
            sender.sendMessage(LegacyText.colorize("&7Or raw path: /onlysleep set <config.path> <value>  e.g. afk-detection.time-seconds 300"));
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
                if (plugin.getSleepManager() != null) plugin.getSleepManager().applyGamerules();
                Map<String, String> ph = new HashMap<>();
                ph.put("key", key);
                ph.put("value", value);
                sender.sendMessage(configManager.getMessage("command.set-success", ph));
                plugin.getLogger().info(sender.getName() + " set " + key + " = " + value);
            }
        } catch (IllegalArgumentException e) {
            Map<String, String> ph = new HashMap<>();
            ph.put("key", key);
            ph.put("error", e.getMessage());
            sender.sendMessage(configManager.getMessage("command.set-fail", ph));
        } catch (Exception e) {
            Map<String, String> ph = new HashMap<>();
            ph.put("key", key);
            ph.put("error", e.getMessage() == null ? "unknown error" : e.getMessage());
            sender.sendMessage(configManager.getMessage("command.set-fail", ph));
            plugin.getLogger().warning("Failed to set config " + key + ": " + e.getMessage());
        }
    }

    boolean applySet(String key, String value) {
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
            case "sleeperonly":
            case "actionbar-sleeper-only":
            case "ui.action-bar.sleeper-only":
                configManager.setValue("ui.action-bar.sleeper-only", parseBool(value));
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
            case "cooldown":
            case "skipcooldown":
            case "skip-cooldown-seconds":
                configManager.setSkipCooldownSeconds(parseNonNegativeInt(value, "cooldown"));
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

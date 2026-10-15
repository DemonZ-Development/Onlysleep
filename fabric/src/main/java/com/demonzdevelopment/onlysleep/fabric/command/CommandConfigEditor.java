package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import net.minecraft.commands.CommandSourceStack;

import java.util.List;
import java.util.Locale;

final class CommandConfigEditor {

    static final List<String> SET_KEYS = List.of(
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

    static final List<String> TOGGLE_KEYS = List.of(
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

    private final OnlysleepMod mod;

    CommandConfigEditor(OnlysleepMod mod) {
        this.mod = mod;
    }

    static List<String> suggestSetValues(String key) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "skiptype", "skip-type" -> List.of("instant", "gradual", "speed");
            case "perworld", "per-world-sleep", "resettime", "reset-time",
                 "clearweather", "clear-weather", "clearthunder", "clear-thunder",
                 "resetweather", "reset-weather", "resetthunder", "reset-thunder",
                 "bossbar", "actionbar", "progressbar", "title", "sounds",
                 "managegamerule", "manage-gamerule", "countafk", "excludeafk" -> List.of("true", "false");
            case "percentage", "sleep-percentage" -> List.of("0", "25", "50", "75", "100");
            default -> List.of("0", "30", "60", "100", "1000");
        };
    }

    void handleSet(CommandSourceStack src, String key, String value) {
        if (!mod.permissions().canConfig(src)) { CommandFeedback.send(src, mod.config().getMessage("command.no-permission")); return; }
        try {
            boolean ok = applySet(key, value);
            if (ok) {
                if (mod.server() != null) mod.sleepManager().applyGamerules(mod.server());
                CommandFeedback.send(src, LegacyText.of("&aSet &b" + key + " &ato &b" + value));
                mod.logger().info("{} set {} = {}", src.getTextName(), key, value);
            }
        } catch (IllegalArgumentException e) {
            CommandFeedback.send(src, LegacyText.of("&c" + e.getMessage()));
        } catch (Exception e) {
            CommandFeedback.send(src, LegacyText.of("&cFailed: " + e.getMessage()));
        }
    }

    private boolean applySet(String key, String value) {
        String k = key.toLowerCase(Locale.ROOT);
        return switch (k) {
            case "percentage", "sleep-percentage" -> {
                int pct;
                try {
                    pct = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Percentage must be 0-100");
                }
                if (pct < 0 || pct > 100) throw new IllegalArgumentException("Percentage must be 0-100");
                if (!mod.config().setSleepPercentage(pct)) throw new IllegalArgumentException("Failed");
                yield true;
            }
            case "skiptype", "skip-type" -> {
                if (!mod.config().setSkipType(value)) throw new IllegalArgumentException("Skip type must be instant, gradual or speed");
                yield true;
            }
            case "perworld", "per-world-sleep" -> { mod.config().setPerWorldSleep(parseBool(value)); yield true; }
            case "skipdelay", "skip-delay-ticks" -> { mod.config().setSkipDelayTicks(parseNonNegativeInt(value, "skipdelay")); yield true; }
            case "morningtime", "morning-time" -> { mod.config().setMorningTime(parseTime(value)); yield true; }
            case "resettime", "reset-time" -> { mod.config().setResetTime(parseBool(value)); yield true; }
            case "gradualspeed", "gradual-skip-speed-ticks" -> { mod.config().setGradualSkipSpeedTicks(parsePositiveInt(value, "gradualspeed")); yield true; }
            case "clearweather", "clear-weather" -> { mod.config().setClearWeather(parseBool(value)); yield true; }
            case "clearthunder", "clear-thunder" -> { mod.config().setClearThunder(parseBool(value)); yield true; }
            case "resetweather", "reset-weather" -> { mod.config().setResetWeather(parseBool(value)); yield true; }
            case "resetthunder", "reset-thunder" -> { mod.config().setResetThunder(parseBool(value)); yield true; }
            case "bossbar" -> { mod.config().setValue("ui.boss-bar.enabled", parseBool(value)); yield true; }
            case "actionbar" -> { mod.config().setValue("ui.action-bar.enabled", parseBool(value)); yield true; }
            case "progressbar" -> { mod.config().setValue("ui.progress-bar.enabled", parseBool(value)); yield true; }
            case "title" -> { mod.config().setValue("ui.title.enabled", parseBool(value)); yield true; }
            case "sounds" -> { mod.config().setValue("sounds.enabled", parseBool(value)); yield true; }
            case "managegamerule", "manage-gamerule" -> { mod.config().setManageGamerule(parseBool(value)); yield true; }
            case "afktime" -> {
                int v = parseNonNegativeInt(value, "afktime");
                mod.config().setValue("afk-detection.time-seconds", v);
                AfkTracker.shutdown();
                if (v > 0) {
                    AfkTracker.init(v);
                }
                yield true;
            }
            case "countafk" -> { mod.config().setValue("count-afk-as-sleeping", parseBool(value)); yield true; }
            case "excludeafk" -> { mod.config().setValue("exclude-afk-from-total", parseBool(value)); yield true; }
            default -> {
                if (!k.contains(".") && !k.contains("-") && !k.contains("_")) throw new IllegalArgumentException("Unknown option '" + key + "'");
                Object inf = inferValue(value);
                mod.config().setValue(k, inf);
                yield true;
            }
        };
    }

    void handleGet(CommandSourceStack src, String key) {
        if (!mod.permissions().canViewStatus(src) && !mod.permissions().canConfig(src)) { CommandFeedback.send(src, mod.config().getMessage("command.no-permission")); return; }
        if (key == null || key.isEmpty()) {
            CommandFeedback.send(src, LegacyText.of("&cUsage: /onlysleep get <option>"));
            CommandFeedback.send(src, LegacyText.of("&epercentage=" + mod.config().getSleepPercentage() + "% skiptype=" + mod.config().getSkipType() + " perworld=" + mod.config().isPerWorldSleep()));
            return;
        }
        String val = resolveGet(key);
        if (val == null) val = mod.config().getValueAsString(key);
        if (val == null) CommandFeedback.send(src, LegacyText.of("&cUnknown option '" + key + "'"));
        else CommandFeedback.send(src, LegacyText.of("&7" + key + " &8= &b" + val));
    }

    private String resolveGet(String key) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "percentage", "sleep-percentage" -> String.valueOf(mod.config().getSleepPercentage());
            case "skiptype", "skip-type" -> mod.config().getSkipType();
            case "perworld", "per-world-sleep" -> String.valueOf(mod.config().isPerWorldSleep());
            case "skipdelay", "skip-delay-ticks" -> String.valueOf(mod.config().getSkipDelayTicks());
            case "morningtime", "morning-time" -> String.valueOf(mod.config().getMorningTime());
            case "resettime", "reset-time" -> String.valueOf(mod.config().isResetTime());
            case "gradualspeed", "gradual-skip-speed-ticks" -> String.valueOf(mod.config().getGradualSkipSpeedTicks());
            case "clearweather", "clear-weather" -> String.valueOf(mod.config().isClearWeather());
            case "clearthunder", "clear-thunder" -> String.valueOf(mod.config().isClearThunder());
            case "bossbar" -> String.valueOf(mod.config().isShowBossBar());
            case "actionbar" -> String.valueOf(mod.config().isShowActionBar());
            case "progressbar" -> String.valueOf(mod.config().isShowProgressBar());
            case "title" -> String.valueOf(mod.config().isShowTitle());
            case "sounds" -> String.valueOf(mod.config().isPlaySounds());
            case "managegamerule", "manage-gamerule" -> String.valueOf(mod.config().isManageGamerule());
            default -> null;
        };
    }

    void handleToggle(CommandSourceStack src, String key) {
        if (!mod.permissions().canConfig(src)) { CommandFeedback.send(src, mod.config().getMessage("command.no-permission")); return; }
        String cur = resolveGet(key);
        if (cur == null) {
            String raw = mod.config().getValueAsString(key);
            if (raw != null && (raw.equalsIgnoreCase("true") || raw.equalsIgnoreCase("false"))) {
                boolean next = !Boolean.parseBoolean(raw);
                mod.config().setValue(key, next);
                if (mod.server() != null) mod.sleepManager().applyGamerules(mod.server());
                CommandFeedback.send(src, LegacyText.of("&aSet &b" + key + " &ato &b" + next));
                return;
            }
            CommandFeedback.send(src, LegacyText.of("&cCannot toggle '" + key + "'"));
            return;
        }
        if (!cur.equalsIgnoreCase("true") && !cur.equalsIgnoreCase("false")) { CommandFeedback.send(src, LegacyText.of("&cNot toggleable: " + cur)); return; }
        boolean next = !Boolean.parseBoolean(cur);
        applySet(key, String.valueOf(next));
        if (mod.server() != null) mod.sleepManager().applyGamerules(mod.server());
        CommandFeedback.send(src, LegacyText.of("&aSet &b" + key + " &ato &b" + next));
    }

    private boolean parseBool(String v) {
        if (v.equalsIgnoreCase("true") || v.equalsIgnoreCase("yes") || v.equalsIgnoreCase("on") || v.equals("1")) return true;
        if (v.equalsIgnoreCase("false") || v.equalsIgnoreCase("no") || v.equalsIgnoreCase("off") || v.equals("0")) return false;
        throw new IllegalArgumentException("Value must be true/false");
    }

    private int parseInt(String v) {
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Must be a number");
        }
    }

    private int parseNonNegativeInt(String v, String field) {
        int parsed = parseInt(v);
        if (parsed < 0) throw new IllegalArgumentException(field + " must be 0 or greater");
        return parsed;
    }

    private int parsePositiveInt(String v, String field) {
        int parsed = parseInt(v);
        if (parsed <= 0) throw new IllegalArgumentException(field + " must be greater than 0");
        return parsed;
    }

    private int parseTime(String v) {
        int parsed = parseInt(v);
        if (parsed < 0 || parsed > 23999) throw new IllegalArgumentException("morningtime must be between 0 and 23999");
        return parsed;
    }

    private Object inferValue(String v) {
        if (v.equalsIgnoreCase("true") || v.equalsIgnoreCase("false")) return Boolean.parseBoolean(v);
        try { return Integer.parseInt(v); } catch (NumberFormatException ignored) {}
        try { return Double.parseDouble(v); } catch (NumberFormatException ignored) {}
        return v;
    }
}

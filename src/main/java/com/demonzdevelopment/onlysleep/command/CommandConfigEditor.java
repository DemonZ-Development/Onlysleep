package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import org.bukkit.command.CommandSender;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class CommandConfigEditor {

    private final Onlysleep plugin;
    private final ConfigManager configManager;
    private final CommandConfigWriter writer;

    CommandConfigEditor(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.writer = new CommandConfigWriter(plugin, configManager);
    }

    void handleSet(CommandSender sender, String[] args) {
        writer.handleSet(sender, args);
    }

    void handleGet(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.status") && !ConfigKeys.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep get <option>"));
            sender.sendMessage(LegacyText.colorize("&7Options: percentage, skiptype, perworld, skipdelay, morningtime, resettime, gradualspeed, clearweather, clearthunder, bossbar, actionbar, etc. Or raw path e.g. afk-detection.time-seconds"));

            sender.sendMessage(LegacyText.colorize("&epercentage=" + configManager.getSleepPercentage() + "%  skiptype=" + configManager.getSkipType() + "  perworld=" + configManager.isPerWorldSleep()));
            return;
        }
        String key = args[1].toLowerCase(Locale.ROOT);
        String val = resolveGet(key);
        if (val == null) val = configManager.getValueAsString(key);
        if (val == null) {
            sender.sendMessage(configManager.getMessage("command.get-fail", Map.of("key", key)));
        } else {
            sender.sendMessage(configManager.getMessage("command.get-success", Map.of("key", key, "value", val)));
        }
    }

    void handleToggle(CommandSender sender, String[] args) {
        if (!ConfigKeys.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep toggle <option>"));
            sender.sendMessage(LegacyText.colorize("&7Toggleable: perworld, resettime, clearweather, clearthunder, resetweather, resetthunder, bossbar, actionbar, sleeperonly, progressbar, title, sounds, managegamerule, countafk, excludeafk"));
            return;
        }
        String key = args[1].toLowerCase(Locale.ROOT);
        String current = resolveGet(key);
        if (current == null) {
            String raw = configManager.getValueAsString(key);
            if (raw != null && (raw.equalsIgnoreCase("true") || raw.equalsIgnoreCase("false"))) {
                boolean next = !Boolean.parseBoolean(raw);
                configManager.setValue(key, next);
                if (plugin.getSleepManager() != null) plugin.getSleepManager().applyGamerules();
                Map<String, String> ph = new HashMap<>();
                ph.put("key", key);
                ph.put("value", String.valueOf(next));
                sender.sendMessage(configManager.getMessage("command.set-success", ph));
                return;
            }
            sender.sendMessage(LegacyText.colorize("&cCannot toggle '" + key + "' - not a boolean option"));
            return;
        }
        if (!current.equalsIgnoreCase("true") && !current.equalsIgnoreCase("false")) {
            sender.sendMessage(LegacyText.colorize("&cOption '" + key + "' is not toggleable (value=" + current + ")"));
            return;
        }
        boolean next = !Boolean.parseBoolean(current);
        writer.applySet(key, String.valueOf(next));
        if (plugin.getSleepManager() != null) plugin.getSleepManager().applyGamerules();
        Map<String, String> ph = new HashMap<>();
        ph.put("key", key);
        ph.put("value", String.valueOf(next));
        sender.sendMessage(configManager.getMessage("command.set-success", ph));
    }

    private String resolveGet(String key) {
        switch (key) {
            case "percentage": case "sleep-percentage": case "sleep_percentage":
                return String.valueOf(configManager.getSleepPercentage());
            case "skiptype": case "skip-type": case "skip_type":
                return configManager.getSkipType();
            case "perworld": case "per-world": case "per-world-sleep": case "per_world_sleep":
                return String.valueOf(configManager.isPerWorldSleep());
            case "skipdelay": case "skip-delay": case "skip-delay-ticks": case "skip_delay_ticks":
                return String.valueOf(configManager.getSkipDelayTicks());
            case "morningtime": case "morning-time": case "morning_time":
                return String.valueOf(configManager.getMorningTime());
            case "resettime": case "reset-time": case "reset_time":
                return String.valueOf(configManager.isResetTime());
            case "gradualspeed": case "gradual-speed": case "gradual-skip-speed-ticks": case "gradual_skip_speed_ticks":
                return String.valueOf(configManager.getGradualSkipSpeedTicks());
            case "clearweather": case "clear-weather":
                return String.valueOf(configManager.isClearWeather());
            case "clearthunder": case "clear-thunder":
                return String.valueOf(configManager.isClearThunder());
            case "resetweather": case "reset-weather":
                return String.valueOf(configManager.isResetWeather());
            case "resetthunder": case "reset-thunder":
                return String.valueOf(configManager.isResetThunder());
            case "bossbar": case "boss-bar": case "ui.boss-bar.enabled":
                return String.valueOf(configManager.isShowBossBar());
            case "actionbar": case "action-bar": case "ui.action-bar.enabled":
                return String.valueOf(configManager.isShowActionBar());
            case "sleeperonly": case "actionbar-sleeper-only": case "ui.action-bar.sleeper-only":
                return String.valueOf(configManager.isActionBarSleeperOnly());
            case "progressbar": case "progress-bar": case "ui.progress-bar.enabled":
                return String.valueOf(configManager.isShowProgressBar());
            case "title": case "ui.title.enabled":
                return String.valueOf(configManager.isShowTitle());
            case "sounds": case "sounds.enabled":
                return String.valueOf(configManager.isPlaySounds());
            case "managegamerule": case "manage-gamerule": case "manage_gamerule":
                return String.valueOf(configManager.isManageGamerule());
            case "afktime": case "afk-time": case "afk-detection.time-seconds":
                return String.valueOf(configManager.getAfkTimeSeconds());
            case "countafk": case "count-afk-as-sleeping":
                return String.valueOf(configManager.isCountAfkAsSleeping());
            case "excludeafk": case "exclude-afk-from-total":
                return String.valueOf(configManager.isExcludeAfkFromTotal());
            case "cooldown": case "skipcooldown": case "skip-cooldown-seconds":
                return String.valueOf(configManager.getSkipCooldownSeconds());
            default:
                return null;
        }
    }
}

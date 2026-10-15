package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import org.bukkit.ChatColor;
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
        if (!ConfigKeys.hasConfigPermission(sender)) {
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
        writer.applySet(key, String.valueOf(next));
        plugin.getSleepManager().applyGamerules();
        Map<String, String> ph = new HashMap<>();
        ph.put("key", key);
        ph.put("value", String.valueOf(next));
        sender.sendMessage(configManager.getMessage("command.set-success", ph));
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
}

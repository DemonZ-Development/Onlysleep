package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.manager.SleepManager;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

final class CommandWorldAdmin {

    private static final List<String> ACTIONS = Arrays.asList("enable", "disable", "list");

    private final Onlysleep plugin;
    private final ConfigManager configManager;

    CommandWorldAdmin(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    static List<String> suggestActions(String current) {
        return ACTIONS.stream().filter(s -> s.startsWith(current)).collect(Collectors.toList());
    }

    static List<String> suggestWorlds(String current) {
        return Bukkit.getWorlds().stream()
            .map(w -> w.getName())
            .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(current))
            .collect(Collectors.toList());
    }

    static List<String> suggestGameModes(String current) {
        return Arrays.stream(GameMode.values())
            .map(g -> g.name())
            .map(String::toLowerCase)
            .filter(n -> n.startsWith(current))
            .collect(Collectors.toList());
    }

    void handleWorld(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.world") && !ConfigKeys.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep world <enable|disable|list> [world]"));
            sender.sendMessage(LegacyText.colorize("&7Current disabled: " + (configManager.getConfig().getStringList("disabled-worlds").isEmpty() ? "none" : String.join(", ", configManager.getConfig().getStringList("disabled-worlds")))));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            List<String> list = configManager.getConfig().getStringList("disabled-worlds");
            sender.sendMessage(LegacyText.colorize("&eDisabled worlds: " + (list.isEmpty() ? "none" : String.join(", ", list))));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep world <enable|disable> <world>"));
            return;
        }
        String world = args[2];
        List<String> disabled = new ArrayList<>(configManager.getConfig().getStringList("disabled-worlds"));
        SleepManager sleepManager = plugin.getSleepManager();
        if (action.equals("disable")) {
            boolean alreadyDisabled = disabled.stream().anyMatch(w -> w.equalsIgnoreCase(world));
            if (alreadyDisabled) {
                sender.sendMessage(LegacyText.colorize("&eWorld '" + world + "' already disabled"));
                return;
            }
            World loaded = Bukkit.getWorld(world);
            String storedName = loaded != null ? loaded.getName() : world;
            disabled.add(storedName);
            configManager.setValue("disabled-worlds", disabled);
            if (sleepManager != null && loaded != null) {
                sleepManager.cleanupWorld(loaded);
            }
            sender.sendMessage(configManager.getMessage("command.world-disabled", Map.of("world", storedName)));
        } else if (action.equals("enable")) {
            String matched = disabled.stream().filter(w -> w.equalsIgnoreCase(world)).findFirst().orElse(null);
            if (matched == null) {
                sender.sendMessage(LegacyText.colorize("&eWorld '" + world + "' already enabled"));
                return;
            }
            disabled.removeIf(w -> w.equalsIgnoreCase(world));
            configManager.setValue("disabled-worlds", disabled);
            sender.sendMessage(configManager.getMessage("command.world-enabled", Map.of("world", matched)));
        } else {
            sender.sendMessage(LegacyText.colorize("&cUse enable/disable/list"));
            return;
        }
        if (sleepManager != null) {
            sleepManager.applyGamerules();
        }
    }

    void handleGamemode(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.gamemode") && !ConfigKeys.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep gamemode <enable|disable|list> [gamemode]"));
            sender.sendMessage(LegacyText.colorize("&7Disabled: " + (configManager.getConfig().getStringList("disabled-gamemodes").isEmpty() ? "none" : String.join(", ", configManager.getConfig().getStringList("disabled-gamemodes")))));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            List<String> list = configManager.getConfig().getStringList("disabled-gamemodes");
            sender.sendMessage(LegacyText.colorize("&eDisabled gamemodes: " + (list.isEmpty() ? "none" : String.join(", ", list))));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep gamemode <enable|disable> <gamemode>"));
            return;
        }
        String gm = args[2].toUpperCase(Locale.ROOT);
        try { GameMode.valueOf(gm); } catch (Exception e) { sender.sendMessage(LegacyText.colorize("&cInvalid gamemode: " + gm + " (SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR)")); return; }
        List<String> disabled = new ArrayList<>(configManager.getConfig().getStringList("disabled-gamemodes"));
        if (action.equals("disable")) {
            if (disabled.contains(gm)) { sender.sendMessage(LegacyText.colorize("&eGamemode '" + gm + "' already disabled")); return; }
            disabled.add(gm);
            configManager.setValue("disabled-gamemodes", disabled);
            sender.sendMessage(configManager.getMessage("command.gamemode-disabled", Map.of("gamemode", gm)));
        } else if (action.equals("enable")) {
            if (!disabled.contains(gm)) { sender.sendMessage(LegacyText.colorize("&eGamemode '" + gm + "' already enabled")); return; }
            disabled.remove(gm);
            configManager.setValue("disabled-gamemodes", disabled);
            sender.sendMessage(configManager.getMessage("command.gamemode-enabled", Map.of("gamemode", gm)));
        } else sender.sendMessage(LegacyText.colorize("&cUse enable/disable/list"));
    }
}

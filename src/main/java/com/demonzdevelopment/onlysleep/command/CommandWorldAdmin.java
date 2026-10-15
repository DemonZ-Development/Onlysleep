package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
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
        if (!sender.hasPermission("onlysleep.world") && !CommandConfigEditor.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep world <enable|disable|list> [world]");
            sender.sendMessage(ChatColor.GRAY + "Current disabled: " + (configManager.getConfig().getStringList("disabled-worlds").isEmpty() ? "none" : String.join(", ", configManager.getConfig().getStringList("disabled-worlds"))));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            List<String> list = configManager.getConfig().getStringList("disabled-worlds");
            sender.sendMessage(ChatColor.YELLOW + "Disabled worlds: " + (list.isEmpty() ? "none" : String.join(", ", list)));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep world <enable|disable> <world>");
            return;
        }
        String world = args[2];
        List<String> disabled = new ArrayList<>(configManager.getConfig().getStringList("disabled-worlds"));
        if (action.equals("disable")) {
            if (disabled.contains(world)) {
                sender.sendMessage(ChatColor.YELLOW + "World '" + world + "' already disabled");
                return;
            }
            disabled.add(world);
            configManager.setValue("disabled-worlds", disabled);
            sender.sendMessage(ChatColor.GREEN + "Disabled world '" + world + "'");
        } else if (action.equals("enable")) {
            if (!disabled.contains(world)) {
                sender.sendMessage(ChatColor.YELLOW + "World '" + world + "' already enabled");
                return;
            }
            disabled.remove(world);
            configManager.setValue("disabled-worlds", disabled);
            sender.sendMessage(ChatColor.GREEN + "Enabled world '" + world + "'");
        } else {
            sender.sendMessage(ChatColor.RED + "Use enable/disable/list");
        }
        plugin.getSleepManager().applyGamerules();
    }

    void handleGamemode(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.gamemode") && !CommandConfigEditor.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep gamemode <enable|disable|list> [gamemode]");
            sender.sendMessage(ChatColor.GRAY + "Disabled: " + (configManager.getConfig().getStringList("disabled-gamemodes").isEmpty() ? "none" : String.join(", ", configManager.getConfig().getStringList("disabled-gamemodes"))));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            List<String> list = configManager.getConfig().getStringList("disabled-gamemodes");
            sender.sendMessage(ChatColor.YELLOW + "Disabled gamemodes: " + (list.isEmpty() ? "none" : String.join(", ", list)));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /onlysleep gamemode <enable|disable> <gamemode>");
            return;
        }
        String gm = args[2].toUpperCase(Locale.ROOT);
        try { GameMode.valueOf(gm); } catch (Exception e) { sender.sendMessage(ChatColor.RED + "Invalid gamemode: " + gm + " (SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR)"); return; }
        List<String> disabled = new ArrayList<>(configManager.getConfig().getStringList("disabled-gamemodes"));
        if (action.equals("disable")) {
            if (disabled.contains(gm)) { sender.sendMessage(ChatColor.YELLOW + "Gamemode '" + gm + "' already disabled"); return; }
            disabled.add(gm);
            configManager.setValue("disabled-gamemodes", disabled);
            sender.sendMessage(ChatColor.GREEN + "Disabled gamemode '" + gm + "'");
        } else if (action.equals("enable")) {
            if (!disabled.contains(gm)) { sender.sendMessage(ChatColor.YELLOW + "Gamemode '" + gm + "' already enabled"); return; }
            disabled.remove(gm);
            configManager.setValue("disabled-gamemodes", disabled);
            sender.sendMessage(ChatColor.GREEN + "Enabled gamemode '" + gm + "'");
        } else sender.sendMessage(ChatColor.RED + "Use enable/disable/list");
    }
}

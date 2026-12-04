package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class OnlysleepCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList("reload", "info", "status", "help", "update", "skip", "set", "get", "toggle", "world", "gamemode", "dump");

    private final CommandConfigEditor configEditor;
    private final CommandWorldAdmin worldAdmin;
    private final CommandDump dumpCommand;
    private final CommandActions actions;

    public OnlysleepCommand(Onlysleep plugin, ConfigManager configManager) {
        this.configEditor = new CommandConfigEditor(plugin, configManager);
        this.worldAdmin = new CommandWorldAdmin(plugin, configManager);
        this.dumpCommand = new CommandDump(plugin, configManager);
        this.actions = new CommandActions(plugin, configManager);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            actions.help(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                actions.reload(sender);
                break;
            case "info":
                actions.info(sender);
                break;
            case "status":
                actions.status(sender);
                break;
            case "help":
                actions.help(sender, label);
                break;
            case "update":
                actions.update(sender);
                break;
            case "skip":
                actions.skip(sender, args);
                break;
            case "set":
                configEditor.handleSet(sender, args);
                break;
            case "get":
                configEditor.handleGet(sender, args);
                break;
            case "toggle":
                configEditor.handleToggle(sender, args);
                break;
            case "world":
                worldAdmin.handleWorld(sender, args);
                break;
            case "gamemode":
                worldAdmin.handleGamemode(sender, args);
                break;
            case "dump":
                dumpCommand.handleDump(sender, args);
                break;

            default:
                actions.help(sender, label);
                break;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream()
                .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String cur = args[1].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "set":
                    return ConfigKeys.suggestSetKeys(cur);
                case "get":
                    return ConfigKeys.suggestSetKeys(cur);
                case "toggle":
                    return ConfigKeys.suggestToggleKeys(cur);
                case "world":
                    return CommandWorldAdmin.suggestActions(cur);
                case "gamemode":
                    return CommandWorldAdmin.suggestActions(cur);
                case "skip":
                    return CommandWorldAdmin.suggestWorlds(cur);
                case "dump":
                    return Arrays.asList("paste").stream().filter(s -> s.startsWith(cur)).collect(Collectors.toList());
            }
        }
        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String cur = args[2].toLowerCase(Locale.ROOT);
            if (sub.equals("set")) {
                return ConfigKeys.suggestSetValues(args[1].toLowerCase(Locale.ROOT), cur);
            }
            if (sub.equals("world") && (args[1].equalsIgnoreCase("enable") || args[1].equalsIgnoreCase("disable"))) {
                return CommandWorldAdmin.suggestWorlds(cur);
            }
            if (sub.equals("gamemode") && (args[1].equalsIgnoreCase("enable") || args[1].equalsIgnoreCase("disable"))) {
                return CommandWorldAdmin.suggestGameModes(cur);
            }
        }
        return new java.util.ArrayList<>();
    }
}

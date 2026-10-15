package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import com.demonzdevelopment.onlysleep.util.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class OnlysleepCommand implements CommandExecutor, TabCompleter {

    private final Onlysleep plugin;
    private final ConfigManager configManager;
    private static final List<String> SUBCOMMANDS = Arrays.asList("reload", "info", "status", "help", "update", "set", "get", "toggle", "world", "gamemode", "dump");

    private final CommandConfigEditor configEditor;
    private final CommandWorldAdmin worldAdmin;
    private final CommandDump dumpCommand;

    public OnlysleepCommand(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.configEditor = new CommandConfigEditor(plugin, configManager);
        this.worldAdmin = new CommandWorldAdmin(plugin, configManager);
        this.dumpCommand = new CommandDump(plugin, configManager);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                handleReload(sender);
                break;
            case "info":
                sendInfo(sender);
                break;
            case "status":
                sendStatus(sender);
                break;
            case "help":
                sendHelp(sender);
                break;
            case "update":
                handleUpdate(sender);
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
                sendHelp(sender);
                break;
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("onlysleep.reload")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }

        try {
            configManager.reload();

            plugin.getSleepManager().applyGamerules();

            AfkTracker.shutdown();
            if (configManager.getAfkTimeSeconds() > 0) {
                AfkTracker.init(plugin);
                plugin.getLogger().info("AFK tracker re-initialised (" + configManager.getAfkTimeSeconds() + "s timeout)");
            }

            OfflinePlayerTracker.shutdown();
            if (configManager.isRequireAllPlayersOnline()) {
                OfflinePlayerTracker.init(plugin);
                plugin.getLogger().info("Offline player tracker re-initialised for require-all-players-online");
            }

            sender.sendMessage(configManager.getMessage("command.reload-success"));
            plugin.getLogger().info("Configuration reloaded by " + sender.getName());
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to reload config: " + e.getMessage());
            sender.sendMessage(configManager.getMessage("command.reload-fail"));
        }
    }

    private void sendInfo(CommandSender sender) {
        if (!sender.hasPermission("onlysleep.info")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }

        String version = plugin.version();
        String author = plugin.authors().isEmpty()
            ? "Demonz Development" : plugin.authors().get(0);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("version", version);
        placeholders.put("author", author);
        placeholders.put("percent", String.valueOf(configManager.getSleepPercentage()));
        placeholders.put("platform", plugin.getPlatform().getDisplayName());

        sender.sendMessage(configManager.getMessage("command.info.header", placeholders));
        sender.sendMessage(configManager.getMessage("command.info.version", placeholders));
        sender.sendMessage(configManager.getMessage("command.info.author", placeholders));
        sender.sendMessage(configManager.getMessage("command.info.status-enabled", placeholders));
        sender.sendMessage(configManager.getMessage("command.info.sleep-pct", placeholders));
        sender.sendMessage(configManager.getMessage("command.info.platform", Map.of("platform", plugin.getPlatform().getDisplayName())));
        sender.sendMessage(configManager.getMessage("command.info.links-header"));
        sender.sendMessage(configManager.getMessage("command.info.link-modrinth"));
        sender.sendMessage(configManager.getMessage("command.info.link-github"));
        sender.sendMessage(configManager.getMessage("command.info.link-website"));
        sender.sendMessage(configManager.getMessage("command.info.link-discord"));
        sender.sendMessage(configManager.getMessage("command.info.footer", placeholders));
    }

    private void sendStatus(CommandSender sender) {
        if (!sender.hasPermission("onlysleep.status")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }

        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&8=== &bOnlysleep Status &8==="));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Platform: &b" + plugin.getPlatform().getDisplayName()));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Minecraft: &b" + PlatformAdapter.getMinecraftVersion()));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Version: &b" + plugin.version()));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Sleep %: &b" + configManager.getSleepPercentage() + "%"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Per-World: &b" + (configManager.isPerWorldSleep() ? "&aYes" : "&cNo")));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Boss Bar: &b" + (configManager.isShowBossBar() ? "&aEnabled" : "&cDisabled")));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&7Skip Type: &b" + configManager.getSkipType()));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
            "&8========================"));
    }

    private void handleUpdate(CommandSender sender) {
        if (!sender.hasPermission("onlysleep.update")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }

        sender.sendMessage(configManager.getMessage("update.checking"));
        plugin.getUpdateChecker().checkAsync().thenAccept(result -> {

            SchedulerAdapter.runGlobalTask(plugin, () -> {
                if (result.isUpdateAvailable()) {
                    Map<String, String> placeholders = new HashMap<>();
                    placeholders.put("new", result.getLatestVersion());
                    placeholders.put("current", plugin.version());
                    sender.sendMessage(configManager.getMessage("update.available", placeholders));
                } else {
                    sender.sendMessage(configManager.getMessage("update.current"));
                }
            });
        }).exceptionally(throwable -> {
            SchedulerAdapter.runGlobalTask(plugin, () ->
                sender.sendMessage(configManager.getMessage("update.check-fail"))
            );
            return null;
        });
    }

    private void sendHelp(CommandSender sender) {
        String cmd = "onlysleep";
        Map<String, String> placeholders = Map.of("cmd", cmd);
        sender.sendMessage(configManager.getMessage("help.header", placeholders));
        sender.sendMessage(configManager.getMessage("help.reload", placeholders));
        sender.sendMessage(configManager.getMessage("help.info", placeholders));
        sender.sendMessage(configManager.getMessage("help.status", placeholders));
        sender.sendMessage(configManager.getMessage("help.update", placeholders));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7/" + cmd + " set <option> <value> &8- &bChange config (try /" + cmd + " set)"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7/" + cmd + " get <option> &8- &bView config value"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7/" + cmd + " toggle <option> &8- &bToggle boolean"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7/" + cmd + " world <enable|disable|list> [world] &8- &bManage disabled worlds"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7/" + cmd + " gamemode <enable|disable|list> [type] &8- &bManage disabled gamemodes"));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7/" + cmd + " dump [paste] &8- &bCreate debug dump"));
        sender.sendMessage(configManager.getMessage("help.help", placeholders));
        sender.sendMessage(configManager.getMessage("help.footer", placeholders));
        if (sender.hasPermission("onlysleep.config") || sender.hasPermission("onlysleep.reload")) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&8--- &bSet Options &8---"));
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7percentage &8<0-100> &7skiptype &8<instant|gradual|speed> &7perworld &8<true|false>"));
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7skipdelay &8<ticks> &7morningtime &8<ticks> &7gradualspeed &8<ticks>"));
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&7clearweather &7clearthunder &7bossbar &7actionbar &7progressbar &7title &7sounds"));
        }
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
                    return CommandConfigEditor.suggestSetKeys(cur);
                case "get":
                    return CommandConfigEditor.suggestSetKeys(cur);
                case "toggle":
                    return CommandConfigEditor.suggestToggleKeys(cur);
                case "world":
                    return CommandWorldAdmin.suggestActions(cur);
                case "gamemode":
                    return CommandWorldAdmin.suggestActions(cur);
                case "dump":
                    return Arrays.asList("paste").stream().filter(s -> s.startsWith(cur)).collect(Collectors.toList());
            }
        }
        if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String cur = args[2].toLowerCase(Locale.ROOT);
            if (sub.equals("set")) {
                return CommandConfigEditor.suggestSetValues(args[1].toLowerCase(Locale.ROOT), cur);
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

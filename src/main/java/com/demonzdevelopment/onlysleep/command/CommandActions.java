package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.manager.SleepManager;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import com.demonzdevelopment.onlysleep.util.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

final class CommandActions {

    private final Onlysleep plugin;
    private final ConfigManager configManager;

    CommandActions(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    void reload(CommandSender sender) {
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

    void info(CommandSender sender) {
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

    void status(CommandSender sender) {
        if (!sender.hasPermission("onlysleep.status")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }

        sender.sendMessage(LegacyText.colorize("&8=== &bOnlysleep Status &8==="));
        sender.sendMessage(LegacyText.colorize(
            "&7Platform: &b" + plugin.getPlatform().getDisplayName()));
        sender.sendMessage(LegacyText.colorize(
            "&7Minecraft: &b" + PlatformAdapter.getMinecraftVersion()));
        sender.sendMessage(LegacyText.colorize(
            "&7Version: &b" + plugin.version()));
        sender.sendMessage(LegacyText.colorize(
            "&7Sleep %: &b" + configManager.getSleepPercentage() + "%"));
        sender.sendMessage(LegacyText.colorize(
            "&7Per-World: &b" + (configManager.isPerWorldSleep() ? "&aYes" : "&cNo")));
        sender.sendMessage(LegacyText.colorize(
            "&7Boss Bar: &b" + (configManager.isShowBossBar() ? "&aEnabled" : "&cDisabled")));
        sender.sendMessage(LegacyText.colorize(
            "&7Skip Type: &b" + configManager.getSkipType()));
        int afkTimeout = configManager.getAfkTimeSeconds();
        sender.sendMessage(LegacyText.colorize(
            "&7AFK Timeout: &b" + (afkTimeout > 0 ? afkTimeout + "s" : "&cDisabled")));
        int cooldown = configManager.getSkipCooldownSeconds();
        sender.sendMessage(LegacyText.colorize(
            "&7Skip Cooldown: &b" + (cooldown > 0 ? cooldown + "s" : "&cDisabled")));

        SleepManager sleepManager = plugin.getSleepManager();
        if (sleepManager != null) {
            if (sender instanceof Player player) {
                sender.sendMessage(LegacyText.colorize("&8--- &bWorld: " + player.getWorld().getName() + " &8---"));
                sendWorldStatus(sender, sleepManager, player.getWorld());
            } else {
                sender.sendMessage(LegacyText.colorize("&8--- &bWorlds &8---"));
                for (World world : Bukkit.getWorlds()) {
                    sendWorldStatus(sender, sleepManager, world);
                }
            }
        }
        sender.sendMessage(LegacyText.colorize(
            "&8========================"));
    }

    private void sendWorldStatus(CommandSender sender, SleepManager sleepManager, World world) {
        if (!configManager.isWorldEnabled(world.getName())) {
            sender.sendMessage(LegacyText.colorize("&7" + world.getName() + "&8: &cDisabled"));
            return;
        }
        int sleeping = sleepManager.getSleepingCount(world);
        int required = sleepManager.getRequiredSleepingCount(world);
        int total = sleepManager.getTotalPlayerCount(world);
        boolean skipping = sleepManager.isSkipScheduled(world);
        int remainingCooldown = sleepManager.getRemainingCooldownSeconds(world);
        String state = SleepManager.isNight(world.getTime())
            ? "Night"
            : ((world.hasStorm() || world.isThundering()) ? "Storm" : "Day");
        StringBuilder line = new StringBuilder();
        line.append("&7").append(world.getName())
            .append("&8: &b").append(sleeping).append("&7/&b").append(required)
            .append(" &8(Eligible: &7").append(total).append("&8) &7[")
            .append(state);
        if (skipping) {
            line.append(", &aSkipping&7");
        }
        if (remainingCooldown > 0) {
            line.append(", &eCooldown ").append(remainingCooldown).append("s&7");
        }
        line.append("]");
        sender.sendMessage(LegacyText.colorize(line.toString()));
    }

    void skip(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.skip") && !sender.hasPermission("onlysleep.admin")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        World targetWorld;
        if (args.length >= 2) {
            targetWorld = Bukkit.getWorld(args[1]);
            if (targetWorld == null) {
                sender.sendMessage(LegacyText.colorize("&cUnknown world '" + args[1] + "'."));
                return;
            }
        } else if (sender instanceof Player player) {
            targetWorld = player.getWorld();
        } else {
            sender.sendMessage(LegacyText.colorize("&cUsage: /onlysleep skip <world>"));
            return;
        }
        if (!configManager.isWorldEnabled(targetWorld.getName())) {
            sender.sendMessage(configManager.getMessage("sleep.world-disabled"));
            return;
        }
        SleepManager sleepManager = plugin.getSleepManager();
        if (sleepManager != null) {
            if (PlatformAdapter.isFolia()) {
                SchedulerAdapter.runGlobalTask(plugin, () -> sleepManager.forceSkipNight(targetWorld));
            } else {
                sleepManager.forceSkipNight(targetWorld);
            }
        }
        sender.sendMessage(configManager.getMessage("command.skip-success", Map.of("world", targetWorld.getName())));
    }

    void update(CommandSender sender) {
        if (!sender.hasPermission("onlysleep.update")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }

        sender.sendMessage(configManager.getMessage("update.checking"));
        plugin.getUpdateChecker().checkAsync().thenAccept(result -> {

            SchedulerAdapter.runGlobalTask(plugin, () -> {
                if (result.isFailed()) {
                    sender.sendMessage(configManager.getMessage("update.check-fail"));
                } else if (result.isUpdateAvailable()) {
                    Map<String, String> placeholders = new HashMap<>();
                    placeholders.put("new", result.getLatestVersion());
                    placeholders.put("current", plugin.version());
                    sender.sendMessage(configManager.getMessage("update.available", placeholders));
                    sender.sendMessage(configManager.getMessage("update.available-links"));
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

    void help(CommandSender sender, String label) {
        String cmd = (label != null && !label.isBlank()) ? label : "onlysleep";
        Map<String, String> placeholders = Map.of("cmd", cmd);
        sender.sendMessage(configManager.getMessage("help.header", placeholders));
        sender.sendMessage(configManager.getMessage("help.reload", placeholders));
        sender.sendMessage(configManager.getMessage("help.info", placeholders));
        sender.sendMessage(configManager.getMessage("help.status", placeholders));
        sender.sendMessage(configManager.getMessage("help.update", placeholders));
        sender.sendMessage(configManager.getMessage("help.set", placeholders));
        sender.sendMessage(configManager.getMessage("help.get", placeholders));
        sender.sendMessage(configManager.getMessage("help.toggle", placeholders));
        sender.sendMessage(configManager.getMessage("help.world", placeholders));
        sender.sendMessage(configManager.getMessage("help.gamemode", placeholders));
        sender.sendMessage(configManager.getMessage("help.dump", placeholders));
        sender.sendMessage(configManager.getMessage("help.skip", placeholders));
        sender.sendMessage(configManager.getMessage("help.help", placeholders));
        sender.sendMessage(configManager.getMessage("help.footer", placeholders));
        if (sender.hasPermission("onlysleep.config") || sender.hasPermission("onlysleep.reload")) {
            sender.sendMessage(LegacyText.colorize("&8--- &bSet Options &8---"));
            sender.sendMessage(LegacyText.colorize("&7percentage &8<0-100> &7skiptype &8<instant|gradual|speed> &7perworld &8<true|false>"));
            sender.sendMessage(LegacyText.colorize("&7skipdelay &8<ticks> &7morningtime &8<ticks> &7gradualspeed &8<ticks> &7cooldown &8<seconds>"));
            sender.sendMessage(LegacyText.colorize("&7clearweather &7clearthunder &7bossbar &7actionbar &7sleeperonly &7progressbar &7title &7sounds"));
        }
    }
}

package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.tracker.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.demonzdevelopment.onlysleep.fabric.util.UpdateChecker;
import net.minecraft.commands.CommandSourceStack;

import java.util.HashMap;
import java.util.Map;

final class CommandActions {

    private final OnlysleepMod mod;

    CommandActions(OnlysleepMod mod) {
        this.mod = mod;
    }

    void help(CommandSourceStack src) {
        CommandFeedback.send(src, mod.config().getMessage("help.header", Map.of("cmd", "onlysleep")));
        CommandFeedback.send(src, mod.config().getMessage("help.reload", Map.of("cmd", "onlysleep")));
        CommandFeedback.send(src, mod.config().getMessage("help.info", Map.of("cmd", "onlysleep")));
        CommandFeedback.send(src, mod.config().getMessage("help.status", Map.of("cmd", "onlysleep")));
        CommandFeedback.send(src, mod.config().getMessage("help.update", Map.of("cmd", "onlysleep")));
        CommandFeedback.send(src, LegacyText.of("&7/onlysleep set <option> <value> &8- &bChange config"));
        CommandFeedback.send(src, LegacyText.of("&7/onlysleep get <option> &8- &bView config"));
        CommandFeedback.send(src, LegacyText.of("&7/onlysleep toggle <option> &8- &bToggle boolean"));
        CommandFeedback.send(src, LegacyText.of("&7/onlysleep world <enable|disable|list> [world] &8- &bManage disabled worlds"));
        CommandFeedback.send(src, LegacyText.of("&7/onlysleep gamemode <enable|disable|list> [type] &8- &bManage disabled gamemodes"));
        CommandFeedback.send(src, LegacyText.of("&7/onlysleep dump [paste] &8- &bCreate debug dump"));
        CommandFeedback.send(src, mod.config().getMessage("help.help", Map.of("cmd", "onlysleep")));
        CommandFeedback.send(src, mod.config().getMessage("help.footer", Map.of("cmd", "onlysleep")));
        if (mod.permissions().canConfig(src)) {
            CommandFeedback.send(src, LegacyText.of("&8--- &bSet Options &8---"));
            CommandFeedback.send(src, LegacyText.of("&7percentage &8<0-100> &7skiptype &8<instant|gradual|speed> &7perworld &8<true|false>"));
            CommandFeedback.send(src, LegacyText.of("&7skipdelay &8<ticks> &7morningtime &8<ticks> &7gradualspeed &8<ticks>"));
            CommandFeedback.send(src, LegacyText.of("&7clearweather &7clearthunder &7bossbar &7actionbar &7progressbar &7title &7sounds"));
        }
    }

    void reload(CommandSourceStack src) {
        if (!mod.permissions().canReload(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }

        try {
            mod.config().reload();
            if (mod.server() != null) {
                mod.sleepManager().applyGamerules(mod.server());
            }

            AfkTracker.shutdown();
            int afkSeconds = mod.config().getAfkTimeSeconds();
            if (afkSeconds > 0) {
                AfkTracker.init(afkSeconds);
            }
            OfflinePlayerTracker.shutdown();
            if (mod.config().isRequireAllPlayersOnline() && mod.server() != null) {
                OfflinePlayerTracker.init(mod.server());
            }

            CommandFeedback.send(src, mod.config().getMessage("command.reload-success"));
            mod.logger().info("Configuration reloaded by {}", src.getTextName());
        } catch (Exception e) {
            mod.logger().error("Failed to reload config: {}", e.getMessage());
            CommandFeedback.send(src, mod.config().getMessage("command.reload-fail"));
        }
    }

    void info(CommandSourceStack src) {
        if (!mod.permissions().canViewInfo(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }

        String version = mod.version();

        Map<String, String> ph = new HashMap<>();
        ph.put("version", version);
        ph.put("author", "Demonz Development");
        ph.put("percent", String.valueOf(mod.config().getSleepPercentage()));
        ph.put("platform", "Fabric");
        ph.put("mcversion", mod.minecraftVersion());

        CommandFeedback.send(src, mod.config().getMessage("command.info.header", ph));
        CommandFeedback.send(src, mod.config().getMessage("command.info.version", ph));
        CommandFeedback.send(src, mod.config().getMessage("command.info.author", ph));
        CommandFeedback.send(src, mod.config().getMessage("command.info.status-enabled", ph));
        CommandFeedback.send(src, mod.config().getMessage("command.info.sleep-pct", ph));
        CommandFeedback.send(src, mod.config().getMessage("command.info.platform", ph));
        CommandFeedback.send(src, mod.config().getMessage("command.info.links-header"));
        CommandFeedback.send(src, mod.config().getMessage("command.info.link-modrinth"));
        CommandFeedback.send(src, mod.config().getMessage("command.info.link-github"));
        CommandFeedback.send(src, mod.config().getMessage("command.info.link-website"));
        CommandFeedback.send(src, mod.config().getMessage("command.info.link-discord"));
        CommandFeedback.send(src, mod.config().getMessage("command.info.footer", ph));
    }

    void status(CommandSourceStack src) {
        if (!mod.permissions().canViewStatus(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }

        CommandFeedback.send(src, LegacyText.of("&8=== &bOnlysleep Status &8==="));
        CommandFeedback.send(src, LegacyText.of("&7Platform: &bFabric &7" + mod.minecraftVersion()));
        CommandFeedback.send(src, LegacyText.of("&7Version: &b" + mod.version()));
        CommandFeedback.send(src, LegacyText.of("&7Sleep Required: &b" + mod.config().getSleepPercentage() + "%"));
        CommandFeedback.send(src, LegacyText.of("&7Skip Type: &b" + mod.config().getSkipType()));
        CommandFeedback.send(src, LegacyText.of("&8========================"));
    }

    void update(CommandSourceStack src) {
        if (!mod.permissions().canCheckUpdates(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }

        CommandFeedback.send(src, mod.config().getMessage("update.checking"));

        UpdateChecker checker = mod.updateChecker();
        if (checker == null) {
            CommandFeedback.send(src, mod.config().getMessage("update.check-fail"));
            return;
        }

        checker.checkAsync().thenAccept(result ->
            mod.scheduler().runSync(() -> {
                if (result.updateAvailable()) {
                    Map<String, String> ph = new HashMap<>();
                    ph.put("new", result.latestVersion());
                    ph.put("current", mod.version());
                    CommandFeedback.send(src, mod.config().getMessage("update.available", ph));
                } else {
                    CommandFeedback.send(src, mod.config().getMessage("update.current"));
                }
            })
        ).exceptionally(t -> {
            mod.scheduler().runSync(() ->
                CommandFeedback.send(src, mod.config().getMessage("update.check-fail")));
            return null;
        });
    }
}

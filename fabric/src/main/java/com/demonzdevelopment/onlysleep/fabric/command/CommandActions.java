package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.tracker.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.demonzdevelopment.onlysleep.fabric.util.NightMath;
import com.demonzdevelopment.onlysleep.fabric.util.UpdateChecker;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

final class CommandActions {

    private final OnlysleepMod mod;

    CommandActions(OnlysleepMod mod) {
        this.mod = mod;
    }

    void help(CommandSourceStack src, String cmd) {
        String label = (cmd == null || cmd.isBlank()) ? "onlysleep" : cmd;
        Map<String, String> ph = Map.of("cmd", label);
        CommandFeedback.send(src, mod.config().getMessage("help.header", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.reload", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.info", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.status", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.update", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.set", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.get", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.toggle", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.world", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.gamemode", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.dump", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.skip", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.help", ph));
        CommandFeedback.send(src, mod.config().getMessage("help.footer", ph));
        if (mod.permissions().canConfig(src)) {
            CommandFeedback.send(src, LegacyText.of("&8--- &bSet Options &8---"));
            CommandFeedback.send(src, LegacyText.of("&7percentage &8<0-100> &7skiptype &8<instant|gradual|speed> &7perworld &8<true|false>"));
            CommandFeedback.send(src, LegacyText.of("&7skipdelay &8<ticks> &7morningtime &8<ticks> &7gradualspeed &8<ticks> &7cooldown &8<seconds>"));
            CommandFeedback.send(src, LegacyText.of("&7clearweather &7clearthunder &7bossbar &7actionbar &7sleeperonly &7progressbar &7title &7sounds"));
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
        CommandFeedback.send(src, LegacyText.of("&7Platform: &bFabric"));
        CommandFeedback.send(src, LegacyText.of("&7Minecraft: &b" + mod.minecraftVersion()));
        CommandFeedback.send(src, LegacyText.of("&7Version: &b" + mod.version()));
        CommandFeedback.send(src, LegacyText.of("&7Sleep %: &b" + mod.config().getSleepPercentage() + "%"));
        CommandFeedback.send(src, LegacyText.of("&7Per-World: &b" + (mod.config().isPerWorldSleep() ? "&aYes" : "&cNo")));
        CommandFeedback.send(src, LegacyText.of("&7Boss Bar: &b" + (mod.config().isShowBossBar() ? "&aEnabled" : "&cDisabled")));
        CommandFeedback.send(src, LegacyText.of("&7Skip Type: &b" + mod.config().getSkipType()));
        int afkTimeout = mod.config().getAfkTimeSeconds();
        CommandFeedback.send(src, LegacyText.of("&7AFK Timeout: &b" + (afkTimeout > 0 ? afkTimeout + "s" : "&cDisabled")));
        int cooldown = mod.config().getSkipCooldownSeconds();
        CommandFeedback.send(src, LegacyText.of("&7Skip Cooldown: &b" + (cooldown > 0 ? cooldown + "s" : "&cDisabled")));

        if (mod.server() != null) {
            if (src.getEntity() instanceof ServerPlayer player) {
                ServerLevel level = player.level();
                CommandFeedback.send(src, LegacyText.of("&8--- &bWorld: " + SleepManager.worldKey(level) + " &8---"));
                sendLevelStatus(src, level);
            } else {
                CommandFeedback.send(src, LegacyText.of("&8--- &bWorlds &8---"));
                for (ServerLevel level : mod.server().getAllLevels()) {
                    sendLevelStatus(src, level);
                }
            }
        }
        CommandFeedback.send(src, LegacyText.of("&8========================"));
    }

    private void sendLevelStatus(CommandSourceStack src, ServerLevel level) {
        String key = SleepManager.worldKey(level);
        if (!mod.config().isWorldEnabled(key)) {
            CommandFeedback.send(src, LegacyText.of("&7" + key + "&8: &cDisabled"));
            return;
        }
        int sleeping = mod.sleepManager().getSleepingCount(level);
        int required = mod.sleepManager().getRequiredSleepingCount(level);
        int total = mod.sleepManager().getTotalPlayerCount(level);
        boolean skipping = mod.sleepManager().isSkipScheduled(level);
        int remainingCooldown = mod.sleepManager().getRemainingCooldownSeconds(level);
        String state = NightMath.isNight(mod.sleepManager().dayTimeOf(level))
            ? "Night"
            : ((level.isRaining() || level.isThundering()) ? "Storm" : "Day");
        StringBuilder line = new StringBuilder();
        line.append("&7").append(key)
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
        CommandFeedback.send(src, LegacyText.of(line.toString()));
    }

    void skip(CommandSourceStack src, String worldArg) {
        if (!mod.permissions().canSkip(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }
        ServerLevel target = null;
        if (worldArg != null && !worldArg.isBlank()) {
            if (mod.server() != null) {
                for (ServerLevel level : mod.server().getAllLevels()) {
                    if (SleepManager.worldKey(level).equalsIgnoreCase(worldArg)
                            || level.dimension().identifier().getPath().equalsIgnoreCase(worldArg)) {
                        target = level;
                        break;
                    }
                }
            }
            if (target == null) {
                CommandFeedback.send(src, LegacyText.of("&cUnknown world '" + worldArg + "'."));
                return;
            }
        } else {
            target = src.getLevel();
        }
        String key = SleepManager.worldKey(target);
        if (!mod.config().isWorldEnabled(key)) {
            CommandFeedback.send(src, mod.config().getMessage("sleep.world-disabled"));
            return;
        }
        mod.sleepManager().forceSkipNight(target);
        CommandFeedback.send(src, mod.config().getMessage("command.skip-success", Map.of("world", key)));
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
                if (result.failed()) {
                    CommandFeedback.send(src, mod.config().getMessage("update.check-fail"));
                } else if (result.updateAvailable()) {
                    Map<String, String> ph = new HashMap<>();
                    ph.put("new", result.latestVersion());
                    ph.put("current", mod.version());
                    CommandFeedback.send(src, mod.config().getMessage("update.available", ph));
                    CommandFeedback.send(src, mod.config().getMessage("update.available-links"));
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

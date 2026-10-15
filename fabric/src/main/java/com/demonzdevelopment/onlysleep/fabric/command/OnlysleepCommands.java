package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.tracker.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.demonzdevelopment.onlysleep.fabric.util.UpdateChecker;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OnlysleepCommands {

    private final OnlysleepMod mod;
    private final CommandConfigEditor configEditor;
    private final CommandWorldAdmin worldAdmin;
    private final CommandDump dumpCommand;

    public OnlysleepCommands(OnlysleepMod mod) {
        this.mod = mod;
        this.configEditor = new CommandConfigEditor(mod);
        this.worldAdmin = new CommandWorldAdmin(mod);
        this.dumpCommand = new CommandDump(mod);
    }

    public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String root : new String[]{"onlysleep", "os", "sleep"}) {
            dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal(root)
                .executes(ctx -> { sendHelp(ctx.getSource()); return Command.SINGLE_SUCCESS; })
                .then(sub("reload"))
                .then(sub("info"))
                .then(sub("status"))
                .then(sub("update"))
                .then(sub("help"))
                .then(setCommand())
                .then(getCommand())
                .then(toggleCommand())
                .then(worldCommand())
                .then(gamemodeCommand())
                .then(dumpCommand())
            );
        }
    }

    private LiteralArgumentBuilder<CommandSourceStack> sub(String name) {
        return Commands.literal(name)
            .executes(ctx -> {
                CommandSourceStack src = ctx.getSource();
                switch (name) {
                    case "reload" -> reload(src);
                    case "info" -> info(src);
                    case "status" -> status(src);
                    case "update" -> update(src);
                    default -> sendHelp(src);
                }
                return Command.SINGLE_SUCCESS;
            });
    }

    private LiteralArgumentBuilder<CommandSourceStack> setCommand() {
        return Commands.literal("set")
            .then(Commands.argument("key", StringArgumentType.word())
                .suggests(suggest(CommandConfigEditor.SET_KEYS))
                .then(Commands.argument("value", StringArgumentType.greedyString())
                    .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                        CommandConfigEditor.suggestSetValues(StringArgumentType.getString(ctx, "key")), b))
                    .executes(ctx -> {
                        String key = StringArgumentType.getString(ctx, "key");
                        String value = StringArgumentType.getString(ctx, "value");
                        configEditor.handleSet(ctx.getSource(), key, value);
                        return Command.SINGLE_SUCCESS;
                    }))
                .executes(ctx -> {
                    CommandFeedback.send(ctx.getSource(), LegacyText.of("&cUsage: /onlysleep set <option> <value>"));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> getCommand() {
        return Commands.literal("get")
            .then(Commands.argument("key", StringArgumentType.word())
                .suggests(suggest(CommandConfigEditor.SET_KEYS))
                .executes(ctx -> {
                    configEditor.handleGet(ctx.getSource(), StringArgumentType.getString(ctx, "key"));
                    return Command.SINGLE_SUCCESS;
                }))
            .executes(ctx -> {
                configEditor.handleGet(ctx.getSource(), "");
                return Command.SINGLE_SUCCESS;
            });
    }

    private LiteralArgumentBuilder<CommandSourceStack> toggleCommand() {
        return Commands.literal("toggle")
            .then(Commands.argument("key", StringArgumentType.word())
                .suggests(suggest(CommandConfigEditor.TOGGLE_KEYS))
                .executes(ctx -> {
                    configEditor.handleToggle(ctx.getSource(), StringArgumentType.getString(ctx, "key"));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> worldCommand() {
        return Commands.literal("world")
            .then(Commands.literal("list").executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "list", null); return Command.SINGLE_SUCCESS; }))
            .then(Commands.literal("enable").then(Commands.argument("world", StringArgumentType.greedyString()).suggests((ctx,b)-> SharedSuggestionProvider.suggest(mod.server()!=null ? java.util.stream.StreamSupport.stream(mod.server().getAllLevels().spliterator(), false).map(l -> SleepManager.worldKey(l)).toList() : List.of(), b)).executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "enable", StringArgumentType.getString(ctx, "world")); return Command.SINGLE_SUCCESS; })))
            .then(Commands.literal("disable").then(Commands.argument("world", StringArgumentType.greedyString()).suggests((ctx,b)-> SharedSuggestionProvider.suggest(mod.server()!=null ? java.util.stream.StreamSupport.stream(mod.server().getAllLevels().spliterator(), false).map(l -> SleepManager.worldKey(l)).toList() : List.of(), b)).executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "disable", StringArgumentType.getString(ctx, "world")); return Command.SINGLE_SUCCESS; })));
    }

    private LiteralArgumentBuilder<CommandSourceStack> gamemodeCommand() {
        return Commands.literal("gamemode")
            .then(Commands.literal("list").executes(ctx -> { worldAdmin.handleGamemode(ctx.getSource(), "list", null); return Command.SINGLE_SUCCESS; }))
            .then(Commands.literal("enable").then(Commands.argument("gm", StringArgumentType.word()).suggests(suggest(List.of("survival","creative","adventure","spectator"))).executes(ctx -> { worldAdmin.handleGamemode(ctx.getSource(), "enable", StringArgumentType.getString(ctx, "gm")); return Command.SINGLE_SUCCESS; })))
            .then(Commands.literal("disable").then(Commands.argument("gm", StringArgumentType.word()).suggests(suggest(List.of("survival","creative","adventure","spectator"))).executes(ctx -> { worldAdmin.handleGamemode(ctx.getSource(), "disable", StringArgumentType.getString(ctx, "gm")); return Command.SINGLE_SUCCESS; })));
    }

    private LiteralArgumentBuilder<CommandSourceStack> dumpCommand() {
        return Commands.literal("dump")
            .executes(ctx -> { dumpCommand.handleDump(ctx.getSource(), false); return Command.SINGLE_SUCCESS; })
            .then(Commands.literal("paste").executes(ctx -> { dumpCommand.handleDump(ctx.getSource(), true); return Command.SINGLE_SUCCESS; }))
            .then(Commands.literal("upload").executes(ctx -> { dumpCommand.handleDump(ctx.getSource(), true); return Command.SINGLE_SUCCESS; }));
    }

    private SuggestionProvider<CommandSourceStack> suggest(List<String> opts) {
        return (ctx, builder) -> SharedSuggestionProvider.suggest(opts, builder);
    }

    private void sendHelp(CommandSourceStack src) {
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

    private void reload(CommandSourceStack src) {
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

    private void info(CommandSourceStack src) {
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

    private void status(CommandSourceStack src) {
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

    private void update(CommandSourceStack src) {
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

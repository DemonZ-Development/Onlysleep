package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;

import java.util.List;
import java.util.stream.StreamSupport;

public class OnlysleepCommands {

    private final OnlysleepMod mod;
    private final CommandConfigEditor configEditor;
    private final CommandWorldAdmin worldAdmin;
    private final CommandDump dumpCommand;
    private final CommandActions actions;

    public OnlysleepCommands(OnlysleepMod mod) {
        this.mod = mod;
        this.configEditor = new CommandConfigEditor(mod);
        this.worldAdmin = new CommandWorldAdmin(mod);
        this.dumpCommand = new CommandDump(mod);
        this.actions = new CommandActions(mod);
    }

    public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String root : new String[]{"onlysleep", "os", "sleep"}) {
            dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal(root)
                .executes(ctx -> { actions.help(ctx.getSource(), root); return Command.SINGLE_SUCCESS; })
                .then(sub("reload", root))
                .then(sub("info", root))
                .then(sub("status", root))
                .then(sub("update", root))
                .then(skipCommand())
                .then(sub("help", root))
                .then(setCommand())
                .then(getCommand())
                .then(toggleCommand())
                .then(worldCommand())
                .then(gamemodeCommand())
                .then(dumpCommand())
            );
        }
    }

    private LiteralArgumentBuilder<CommandSourceStack> sub(String name, String root) {
        return Commands.literal(name)
            .executes(ctx -> {
                CommandSourceStack src = ctx.getSource();
                switch (name) {
                    case "reload" -> actions.reload(src);
                    case "info" -> actions.info(src);
                    case "status" -> actions.status(src);
                    case "update" -> actions.update(src);
                    default -> actions.help(src, root);
                }
                return Command.SINGLE_SUCCESS;
            });
    }

    private LiteralArgumentBuilder<CommandSourceStack> skipCommand() {
        return Commands.literal("skip")
            .executes(ctx -> {
                actions.skip(ctx.getSource(), null);
                return Command.SINGLE_SUCCESS;
            })
            .then(Commands.argument("world", StringArgument.greedyString())
                .suggests(suggestWorlds())
                .executes(ctx -> {
                    actions.skip(ctx.getSource(), StringArgument.getString(ctx, "world"));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> setCommand() {
        return Commands.literal("set")
            .then(Commands.argument("key", StringArgument.word())
                .suggests(suggest(CommandConfigEditor.SET_KEYS))
                .then(Commands.argument("value", StringArgument.greedyString())
                    .suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> SuggestionContext.suggest(
                        CommandConfigEditor.suggestSetValues(StringArgument.getString(ctx, "key")), builder)))
                    .executes(ctx -> {
                        String key = StringArgument.getString(ctx, "key");
                        String value = StringArgument.getString(ctx, "value");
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
            .then(Commands.argument("key", StringArgument.word())
                .suggests(suggest(CommandConfigEditor.SET_KEYS))
                .executes(ctx -> {
                    configEditor.handleGet(ctx.getSource(), StringArgument.getString(ctx, "key"));
                    return Command.SINGLE_SUCCESS;
                }))
            .executes(ctx -> {
                configEditor.handleGet(ctx.getSource(), "");
                return Command.SINGLE_SUCCESS;
            });
    }

    private LiteralArgumentBuilder<CommandSourceStack> toggleCommand() {
        return Commands.literal("toggle")
            .then(Commands.argument("key", StringArgument.word())
                .suggests(suggest(CommandConfigEditor.TOGGLE_KEYS))
                .executes(ctx -> {
                    configEditor.handleToggle(ctx.getSource(), StringArgument.getString(ctx, "key"));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> worldCommand() {
        return Commands.literal("world")
            .then(Commands.literal("list").executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "list", null); return Command.SINGLE_SUCCESS; }))
            .then(Commands.literal("enable").then(Commands.argument("world", StringArgument.greedyString()).suggests(suggestWorlds()).executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "enable", StringArgument.getString(ctx, "world")); return Command.SINGLE_SUCCESS; })))
            .then(Commands.literal("disable").then(Commands.argument("world", StringArgument.greedyString()).suggests(suggestWorlds()).executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "disable", StringArgument.getString(ctx, "world")); return Command.SINGLE_SUCCESS; })));
    }

    private LiteralArgumentBuilder<CommandSourceStack> gamemodeCommand() {
        return Commands.literal("gamemode")
            .then(Commands.literal("list").executes(ctx -> { worldAdmin.handleGamemode(ctx.getSource(), "list", null); return Command.SINGLE_SUCCESS; }))
            .then(Commands.literal("enable").then(Commands.argument("gm", StringArgument.word()).suggests(suggest(List.of("survival","creative","adventure","spectator"))).executes(ctx -> { worldAdmin.handleGamemode(ctx.getSource(), "enable", StringArgument.getString(ctx, "gm")); return Command.SINGLE_SUCCESS; })))
            .then(Commands.literal("disable").then(Commands.argument("gm", StringArgument.word()).suggests(suggest(List.of("survival","creative","adventure","spectator"))).executes(ctx -> { worldAdmin.handleGamemode(ctx.getSource(), "disable", StringArgument.getString(ctx, "gm")); return Command.SINGLE_SUCCESS; })));
    }

    private LiteralArgumentBuilder<CommandSourceStack> dumpCommand() {
        return Commands.literal("dump")
            .executes(ctx -> { dumpCommand.handleDump(ctx.getSource(), false); return Command.SINGLE_SUCCESS; })
            .then(Commands.literal("paste").executes(ctx -> { dumpCommand.handleDump(ctx.getSource(), true); return Command.SINGLE_SUCCESS; }))
            .then(Commands.literal("upload").executes(ctx -> { dumpCommand.handleDump(ctx.getSource(), true); return Command.SINGLE_SUCCESS; }));
    }

    private SuggestionProvider<CommandSourceStack> suggest(List<String> opts) {
        return SuggestionProviders.serverOnly((server, ctx, builder) -> SuggestionContext.suggest(opts, builder));
    }

    private SuggestionProvider<CommandSourceStack> suggestWorlds() {
        return SuggestionProviders.serverOnly((server, ctx, builder) -> SuggestionContext.suggest(
            server != null
                ? StreamSupport.stream(server.getAllLevels().spliterator(), false).map(SleepManager::worldKey).toList()
                : List.of(), builder));
    }
}

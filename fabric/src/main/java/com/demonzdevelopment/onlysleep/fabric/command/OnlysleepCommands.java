package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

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
            .then(Commands.argument("world", StringArgumentType.greedyString())
                .suggests((ctx, b) -> suggestOptions(
                    mod.server() != null
                        ? java.util.stream.StreamSupport.stream(mod.server().getAllLevels().spliterator(), false)
                            .map(SleepManager::worldKey).toList()
                        : List.of(), b))
                .executes(ctx -> {
                    actions.skip(ctx.getSource(), StringArgumentType.getString(ctx, "world"));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private LiteralArgumentBuilder<CommandSourceStack> setCommand() {
        return Commands.literal("set")
            .then(Commands.argument("key", StringArgumentType.word())
                .suggests(suggest(CommandConfigEditor.SET_KEYS))
                .then(Commands.argument("value", StringArgumentType.greedyString())
                    .suggests((ctx, b) -> suggestOptions(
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
            .then(Commands.literal("enable").then(Commands.argument("world", StringArgumentType.greedyString()).suggests((ctx,b)-> suggestOptions(mod.server()!=null ? java.util.stream.StreamSupport.stream(mod.server().getAllLevels().spliterator(), false).map(l -> SleepManager.worldKey(l)).toList() : List.of(), b)).executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "enable", StringArgumentType.getString(ctx, "world")); return Command.SINGLE_SUCCESS; })))
            .then(Commands.literal("disable").then(Commands.argument("world", StringArgumentType.greedyString()).suggests((ctx,b)-> suggestOptions(mod.server()!=null ? java.util.stream.StreamSupport.stream(mod.server().getAllLevels().spliterator(), false).map(l -> SleepManager.worldKey(l)).toList() : List.of(), b)).executes(ctx -> { worldAdmin.handleWorld(ctx.getSource(), "disable", StringArgumentType.getString(ctx, "world")); return Command.SINGLE_SUCCESS; })));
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
        return (ctx, builder) -> suggestOptions(opts, builder);
    }

    private static CompletableFuture<Suggestions> suggestOptions(Iterable<String> options, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (matchesAtWordBoundary(remaining, option.toLowerCase(Locale.ROOT))) {
                builder.suggest(option);
            }
        }
        return builder.buildFuture();
    }

    private static boolean matchesAtWordBoundary(String remaining, String option) {
        int segmentStart = 0;
        while (true) {
            if (option.startsWith(remaining, segmentStart)) {
                return true;
            }
            int separator = indexOfSeparator(option, segmentStart);
            if (separator < 0) {
                return false;
            }
            segmentStart = separator + 1;
        }
    }

    private static int indexOfSeparator(String value, int fromIndex) {
        for (int i = fromIndex; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '.' || c == '_' || c == '/') {
                return i;
            }
        }
        return -1;
    }
}

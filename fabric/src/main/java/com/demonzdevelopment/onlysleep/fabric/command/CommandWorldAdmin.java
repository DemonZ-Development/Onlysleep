package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

final class CommandWorldAdmin {

    private final OnlysleepMod mod;

    CommandWorldAdmin(OnlysleepMod mod) {
        this.mod = mod;
    }

    void handleWorld(CommandSourceStack src, String rawAction, String world) {
        if (!mod.permissions().canManageWorld(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }
        final String action = rawAction == null ? "list" : rawAction;
        if (action.equals("list")) {
            var list = mod.config().getStringList("disabled-worlds");
            CommandFeedback.send(src, LegacyText.of("&eDisabled worlds: " + (list.isEmpty() ? "none" : String.join(", ", list))));
            if (world == null) return;
        }
        if (world == null) {
            CommandFeedback.send(src, LegacyText.of("&cUsage: /onlysleep world <enable|disable|list> [world]"));
            return;
        }
        var disabled = new ArrayList<>(mod.config().getStringList("disabled-worlds"));
        if (action.equals("disable")) {
            boolean alreadyDisabled = disabled.stream().anyMatch(w -> w.equalsIgnoreCase(world));
            if (alreadyDisabled) {
                CommandFeedback.send(src, LegacyText.of("&eAlready disabled"));
                return;
            }
            String storedName = world;
            ServerLevel matchedLevel = null;
            if (mod.server() != null) {
                for (ServerLevel level : mod.server().getAllLevels()) {
                    String key = SleepManager.worldKey(level);
                    if (key.equalsIgnoreCase(world)) {
                        storedName = key;
                        matchedLevel = level;
                        break;
                    }
                }
            }
            disabled.add(storedName);
            mod.config().setValue("disabled-worlds", disabled);
            if (matchedLevel != null) {
                mod.sleepManager().cleanupWorld(matchedLevel);
            }
            CommandFeedback.send(src, mod.config().getMessage("command.world-disabled", Map.of("world", storedName)));
        } else if (action.equals("enable")) {
            String matched = disabled.stream().filter(w -> w.equalsIgnoreCase(world)).findFirst().orElse(null);
            if (matched == null) {
                CommandFeedback.send(src, LegacyText.of("&eAlready enabled"));
                return;
            }
            disabled.removeIf(w -> w.equalsIgnoreCase(world));
            mod.config().setValue("disabled-worlds", disabled);
            CommandFeedback.send(src, mod.config().getMessage("command.world-enabled", Map.of("world", matched)));
        }
        if (mod.server() != null) {
            mod.sleepManager().applyGamerules(mod.server());
        }
    }

    void handleGamemode(CommandSourceStack src, String rawAction, String gm) {
        if (!mod.permissions().canManageGamemode(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }
        final String action = rawAction == null ? "list" : rawAction;
        if (action.equals("list")) {
            var list = mod.config().getStringList("disabled-gamemodes");
            CommandFeedback.send(src, LegacyText.of("&eDisabled gamemodes: " + (list.isEmpty() ? "none" : String.join(", ", list))));
            if (gm == null) return;
        }
        if (gm == null) {
            CommandFeedback.send(src, LegacyText.of("&cUsage: /onlysleep gamemode <enable|disable|list> [gamemode]"));
            return;
        }
        String upper = gm.toUpperCase(Locale.ROOT);
        try {
            net.minecraft.world.level.GameType.valueOf(upper);
        } catch (Exception e) {
            CommandFeedback.send(src, LegacyText.of("&cInvalid gamemode: " + gm));
            return;
        }
        var disabled = new ArrayList<>(mod.config().getStringList("disabled-gamemodes"));
        if (action.equals("disable")) {
            if (disabled.contains(upper)) {
                CommandFeedback.send(src, LegacyText.of("&eAlready disabled"));
                return;
            }
            disabled.add(upper);
            mod.config().setValue("disabled-gamemodes", disabled);
            CommandFeedback.send(src, mod.config().getMessage("command.gamemode-disabled", Map.of("gamemode", upper)));
        } else if (action.equals("enable")) {
            if (!disabled.contains(upper)) {
                CommandFeedback.send(src, LegacyText.of("&eAlready enabled"));
                return;
            }
            disabled.remove(upper);
            mod.config().setValue("disabled-gamemodes", disabled);
            CommandFeedback.send(src, mod.config().getMessage("command.gamemode-enabled", Map.of("gamemode", upper)));
        }
    }
}

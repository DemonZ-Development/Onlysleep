package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import net.minecraft.commands.CommandSourceStack;

import java.util.ArrayList;
import java.util.Locale;

final class CommandWorldAdmin {

    private final OnlysleepMod mod;

    CommandWorldAdmin(OnlysleepMod mod) {
        this.mod = mod;
    }

    void handleWorld(CommandSourceStack src, String rawAction, String world) {
        if (!mod.permissions().canManageWorld(src)) { CommandFeedback.send(src, mod.config().getMessage("command.no-permission")); return; }
        final String action = rawAction == null ? "list" : rawAction;
        if (action.equals("list")) {
            var list = mod.config().getStringList("disabled-worlds");
            CommandFeedback.send(src, LegacyText.of("&eDisabled worlds: " + (list.isEmpty() ? "none" : String.join(", ", list))));
            if (world == null) return;
        }
        if (world == null) { CommandFeedback.send(src, LegacyText.of("&cUsage: /onlysleep world <enable|disable|list> [world]")); return; }
        var disabled = new ArrayList<>(mod.config().getStringList("disabled-worlds"));
        if (action.equals("disable")) {
            if (disabled.contains(world)) { CommandFeedback.send(src, LegacyText.of("&eAlready disabled")); return; }
            disabled.add(world); mod.config().setValue("disabled-worlds", disabled); CommandFeedback.send(src, LegacyText.of("&aDisabled " + world));
        } else if (action.equals("enable")) {
            if (!disabled.contains(world)) { CommandFeedback.send(src, LegacyText.of("&eAlready enabled")); return; }
            disabled.remove(world); mod.config().setValue("disabled-worlds", disabled); CommandFeedback.send(src, LegacyText.of("&aEnabled " + world));
        }
        if (mod.server() != null) mod.sleepManager().applyGamerules(mod.server());
    }

    void handleGamemode(CommandSourceStack src, String rawAction, String gm) {
        if (!mod.permissions().canManageGamemode(src)) { CommandFeedback.send(src, mod.config().getMessage("command.no-permission")); return; }
        final String action = rawAction == null ? "list" : rawAction;
        if (action.equals("list")) {
            var list = mod.config().getStringList("disabled-gamemodes");
            CommandFeedback.send(src, LegacyText.of("&eDisabled gamemodes: " + (list.isEmpty() ? "none" : String.join(", ", list))));
            if (gm == null) return;
        }
        if (gm == null) { CommandFeedback.send(src, LegacyText.of("&cUsage: /onlysleep gamemode <enable|disable|list> [gamemode]")); return; }
        String upper = gm.toUpperCase(Locale.ROOT);
        try { net.minecraft.world.level.GameType.valueOf(upper); } catch (Exception e) { CommandFeedback.send(src, LegacyText.of("&cInvalid gamemode: " + gm)); return; }
        var disabled = new ArrayList<>(mod.config().getStringList("disabled-gamemodes"));
        if (action.equals("disable")) {
            if (disabled.contains(upper)) { CommandFeedback.send(src, LegacyText.of("&eAlready disabled")); return; }
            disabled.add(upper); mod.config().setValue("disabled-gamemodes", disabled); CommandFeedback.send(src, LegacyText.of("&aDisabled " + upper));
        } else if (action.equals("enable")) {
            if (!disabled.contains(upper)) { CommandFeedback.send(src, LegacyText.of("&eAlready enabled")); return; }
            disabled.remove(upper); mod.config().setValue("disabled-gamemodes", disabled); CommandFeedback.send(src, LegacyText.of("&aEnabled " + upper));
        }
    }
}

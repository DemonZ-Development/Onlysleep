package com.demonzdevelopment.onlysleep.fabric;

import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

public class PermissionHandler {

    private final OnlysleepMod mod;

    public PermissionHandler(OnlysleepMod mod) {
        this.mod = mod;
    }

    public boolean isExempt(ServerPlayer player) {
        return Permissions.check(player, "onlysleep.exempt", false);
    }

    public boolean canReload(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.reload", PermissionLevel.byId(2));
    }

    public boolean canViewInfo(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.info", PermissionLevel.byId(2));
    }

    public boolean canViewStatus(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.status", PermissionLevel.byId(2));
    }

    public boolean canCheckUpdates(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.update", PermissionLevel.byId(2));
    }

    public boolean shouldNotifyUpdates(ServerPlayer player) {
        return Permissions.check(player, "onlysleep.update", PermissionLevel.byId(2));
    }

    public boolean isHalloweenRecipient(ServerPlayer player) {
        return (mod.server() != null && mod.server().getPlayerList().isOp(player.nameAndId()))
            || Permissions.check(player, "onlysleep.admin", false);
    }

    public boolean canConfig(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.config", PermissionLevel.byId(2)) || Permissions.check(source, "onlysleep.reload", PermissionLevel.byId(2)) || Permissions.check(source, "onlysleep.admin", PermissionLevel.byId(2));
    }

    public boolean canDump(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.dump", PermissionLevel.byId(2)) || Permissions.check(source, "onlysleep.admin", PermissionLevel.byId(2)) || canConfig(source);
    }

    public boolean canManageWorld(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.world", PermissionLevel.byId(2)) || canConfig(source);
    }

    public boolean canManageGamemode(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.gamemode", PermissionLevel.byId(2)) || canConfig(source);
    }

    public boolean canSkip(CommandSourceStack source) {
        return Permissions.check(source, "onlysleep.skip", PermissionLevel.byId(2))
            || Permissions.check(source, "onlysleep.admin", PermissionLevel.byId(2));
    }
}

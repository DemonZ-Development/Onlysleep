package com.demonzdevelopment.onlysleep.fabric.command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

final class CommandFeedback {

    private CommandFeedback() {}

    static void send(CommandSourceStack src, MutableComponent message) {
        ServerPlayer player = src.getPlayer();
        if (player != null) {
            player.sendSystemMessage(message);
        } else {
            src.sendSuccess(() -> message, false);
        }
    }
}

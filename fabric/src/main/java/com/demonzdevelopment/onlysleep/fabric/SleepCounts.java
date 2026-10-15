package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.tracker.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.fabric.util.NightMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class SleepCounts {

    private final OnlysleepMod mod;
    private final FabricConfigManager config;
    private final Map<ServerLevel, Set<UUID>> sleepingPlayers;

    SleepCounts(OnlysleepMod mod, FabricConfigManager config, Map<ServerLevel, Set<UUID>> sleepingPlayers) {
        this.mod = mod;
        this.config = config;
        this.sleepingPlayers = sleepingPlayers;
    }

    int getRequiredSleepingCount(ServerLevel level) {
        if (config.isRequireAllPlayersOnline() && OfflinePlayerTracker.hasOfflinePlayers()) {
            return Integer.MAX_VALUE;
        }
        int total = getTotalPlayerCount(level);
        return NightMath.requiredSleepers(total, config.getSleepPercentage());
    }

    int getSleepingCount(ServerLevel level) {
        Set<UUID> sleeping = sleepingPlayers.get(level);

        int count = 0;
        if (sleeping != null) {
            for (UUID uuid : sleeping) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
                if (player != null && !player.hasDisconnected()) count++;
            }
        }

        if (config.isCountAfkAsSleeping()) {
            for (ServerPlayer player : eligiblePlayers(level)) {
                if (mod.permissions().isExempt(player)) continue;
                boolean alreadyCounted = sleeping != null && sleeping.contains(player.getUUID());
                if (AfkTracker.isAfk(player) && !alreadyCounted) count++;
            }
        }

        return count;
    }

    int getTotalPlayerCount(ServerLevel level) {
        int count = 0;
        for (ServerPlayer player : eligiblePlayers(level)) {
            String gamemode = player.gameMode.getGameModeForPlayer().name();
            if (gamemode.equals("SPECTATOR") && !config.isCountSpectators()) continue;
            if (gamemode.equals("CREATIVE") && config.isIgnoreCreativeMode()) continue;
            if (config.isGameModeDisabled(gamemode)) continue;
            if (player.getAbilities().flying && !config.isCountFlying()) continue;
            if (config.isExcludeAfkFromTotal() && AfkTracker.isAfk(player)) continue;
            count++;
        }
        return count;
    }

    private Iterable<ServerPlayer> eligiblePlayers(ServerLevel level) {
        if (config.isPerWorldSleep()) {
            return level.players();
        }
        return level.getServer().getPlayerList().getPlayers();
    }
}

package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class SleepGamerules {

    private final OnlysleepMod mod;
    private final FabricConfigManager config;
    private final Map<ServerLevel, Integer> originalValues = new ConcurrentHashMap<>();

    SleepGamerules(OnlysleepMod mod, FabricConfigManager config) {
        this.mod = mod;
        this.config = config;
    }

    void applyAll(MinecraftServer server) {
        if (!config.isManageGamerule()) {
            for (ServerLevel level : new HashSet<>(originalValues.keySet())) {
                restore(level);
            }
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            apply(level);
        }
    }

    void apply(ServerLevel level) {
        if (!config.isManageGamerule() || !config.isWorldEnabled(SleepManager.worldKey(level))) {
            restore(level);
            return;
        }

        originalValues.putIfAbsent(level, currentSleepPercentage(level));
        level.getGameRules().set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, 101, level.getServer());
    }

    void restoreAll() {
        for (ServerLevel level : new HashSet<>(originalValues.keySet())) {
            restore(level);
        }
    }

    void clear() {
        originalValues.clear();
    }

    void restore(ServerLevel level) {
        Integer original = originalValues.remove(level);
        if (original == null) return;
        try {
            level.getGameRules().set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, original, level.getServer());
        } catch (Exception e) {
            mod.logger().warn("Could not restore gamerule for {}: {}", SleepManager.worldKey(level), e.getMessage());
        }
    }

    private static int currentSleepPercentage(ServerLevel level) {
        return level.getGameRules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE);
    }
}

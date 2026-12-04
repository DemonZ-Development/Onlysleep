package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.api.events.SleepCancelEvent;
import com.demonzdevelopment.onlysleep.fabric.api.events.SleepStartEvent;
import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import com.demonzdevelopment.onlysleep.fabric.time.LevelTime;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SleepManager {

    private final OnlysleepMod mod;
    private final FabricConfigManager config;
    private final LevelTime time;
    private final SleepGamerules gamerules;
    private final SleepCounts counts;
    private final SleepEffects effects;
    private final SkipCoordinator skip;

    private final Map<ServerLevel, Set<UUID>> sleepingPlayers = new ConcurrentHashMap<>();

    public SleepManager(OnlysleepMod mod) {
        this.mod = mod;
        this.config = mod.config();
        this.time = new LevelTime(mod);
        this.gamerules = new SleepGamerules(mod, config);
        this.counts = new SleepCounts(mod, config, sleepingPlayers);
        this.effects = new SleepEffects(mod, config);
        this.skip = new SkipCoordinator(mod, config, mod.scheduler(), time, counts, effects, sleepingPlayers);
    }

    public void applyGamerules(MinecraftServer server) {
        gamerules.applyAll(server);
    }

    public void applyGamerule(ServerLevel level) {
        gamerules.apply(level);
    }

    public void restoreGamerules() {
        gamerules.restoreAll();
    }

    public long dayTimeOf(ServerLevel level) {
        return time.dayTimeOf(level);
    }

    public void setDayTime(ServerLevel level, long targetTickOfDay) {
        time.setDayTime(level, targetTickOfDay);
    }

    public void wakeFromSleep(ServerLevel level) {
        time.wakeFromSleep(level);
    }

    public void onBedEnter(ServerPlayer player) {
        ServerLevel level = player.level();
        if (!config.isWorldEnabled(worldKey(level))) return;

        String gamemode = player.gameMode.getGameModeForPlayer().name();
        if (config.isGameModeDisabled(gamemode)) return;
        if (gamemode.equals("CREATIVE") && config.isIgnoreCreativeMode()) return;

        if (skip.isSkipScheduled(level)) {
            player.sendSystemMessage(config.getMessage("sleep.already-skipping"));
            return;
        }

        int cooldown = skip.getRemainingCooldownSeconds(level);
        if (cooldown > 0) {
            player.sendSystemMessage(config.getMessage("sleep.cooldown", Map.of("seconds", String.valueOf(cooldown))));
            return;
        }

        sleepingPlayers.computeIfAbsent(level, k -> ConcurrentHashMap.newKeySet()).add(player.getUUID());


        try {
            int cur = getSleepingCount(level);
            int req = getRequiredSleepingCount(level);
            SleepStartEvent ev = new SleepStartEvent(player, cur, req);
            SleepStartEvent.EVENT.invoker().onSleepStart(ev);
            if (ev.isCancelled()) {
                var set = sleepingPlayers.get(level);
                if (set != null) { set.remove(player.getUUID()); if (set.isEmpty()) sleepingPlayers.remove(level); }
                return;
            }
        } catch (RuntimeException exception) {
            mod.logger().warn("SleepStartEvent listener failed", exception);
        }

        Map<String, String> ph = new HashMap<>();
        ph.put("player", player.getName().getString());
        ph.put("count", String.valueOf(getSleepingCount(level)));
        ph.put("required", String.valueOf(getRequiredSleepingCount(level)));

        MutableComponent message = config.getMessage("sleep.start-sleep", ph);
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(message);
        }

        if (config.isPlaySounds()) {
            effects.playSound(level, config.getNightSound(),
                config.getNightSoundVolume(), config.getNightSoundPitch());
        }

        skip.checkSleepStatus(level);
    }

    public void onBedLeave(ServerPlayer player) {
        depart(player, SleepCancelEvent.Cause.BED_LEAVE, true);
    }

    public void onQuit(ServerPlayer player) {
        ServerLevel level = player.level();
        boolean skipActive = skip.isSkipActive(level);

        depart(player, SleepCancelEvent.Cause.QUIT, false);

        if (!skipActive) {
            skip.checkSleepStatus(level);
        }
    }

    private void depart(ServerPlayer player, SleepCancelEvent.Cause cause, boolean announce) {
        ServerLevel level = player.level();
        removeSleeper(level, player.getUUID());

        if (skip.isSkipActive(level) && skip.isSkipCompleting(level)) {
            return;
        }

        if (!skip.isSkipScheduled(level)) return;

        int required = getRequiredSleepingCount(level);
        int current = getSleepingCount(level);
        if (current >= required) return;

        if (announce) {
            Map<String, String> ph = new HashMap<>();
            ph.put("player", player.getName().getString());
            MutableComponent message = config.getMessage("sleep.cancelled", ph);
            for (ServerPlayer p : level.players()) {
                p.sendSystemMessage(message);
            }
        }

        fireSleepCancel(player, cause);
        skip.cancelSkip(level);
    }

    private void removeSleeper(ServerLevel level, UUID uuid) {
        Set<UUID> players = sleepingPlayers.get(level);
        if (players != null) {
            players.remove(uuid);
            if (players.isEmpty()) sleepingPlayers.remove(level);
        }
    }

    private void fireSleepCancel(ServerPlayer player, SleepCancelEvent.Cause cause) {
        ServerLevel level = player.level();
        try {
            SleepCancelEvent event = new SleepCancelEvent(
                player,
                cause,
                getSleepingCount(level),
                getRequiredSleepingCount(level)
            );
            SleepCancelEvent.EVENT.invoker().onSleepCancel(event);
        } catch (RuntimeException exception) {
            mod.logger().warn("SleepCancelEvent listener failed", exception);
        }
    }

    public boolean isSkipScheduled(ServerLevel level) {
        return skip.isSkipScheduled(level);
    }

    public boolean isPlayerSleeping(ServerPlayer player) {
        Set<UUID> players = sleepingPlayers.get(player.level());
        return players != null && players.contains(player.getUUID());
    }

    public void updateSleepStatus(ServerLevel level) {
        skip.updateSleepStatus(level);
    }

    public Set<UUID> getSleepingPlayers(ServerLevel level) {
        Set<UUID> players = sleepingPlayers.get(level);
        return players == null ? null : Set.copyOf(players);
    }

    public int getRequiredSleepingCount(ServerLevel level) {
        return counts.getRequiredSleepingCount(level);
    }

    public int getSleepingCount(ServerLevel level) {
        return counts.getSleepingCount(level);
    }

    public int getTotalPlayerCount(ServerLevel level) {
        return counts.getTotalPlayerCount(level);
    }

    public int getRemainingCooldownSeconds(ServerLevel level) {
        return skip.getRemainingCooldownSeconds(level);
    }

    public void cleanupWorld(ServerLevel level) {
        gamerules.restore(level);
        skip.cancelSkip(level);
        skip.clearCooldown(level);
        sleepingPlayers.remove(level);
    }

    public void shutdown() {
        skip.shutdown();
        effects.shutdown();
        sleepingPlayers.clear();
        gamerules.clear();
    }

    public void forceSkipNight(ServerLevel level) {
        skip.forceSkipNight(level);
    }

    public static String worldKey(ServerLevel level) {
        return level.dimension().identifier().toString();
    }
}

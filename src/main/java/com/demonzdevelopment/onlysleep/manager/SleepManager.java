package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.common.SleepMath;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SleepManager {

    public static final long NIGHT_START_TICK = SleepMath.NIGHT_START_TICK;

    public static final long NIGHT_END_TICK = SleepMath.NIGHT_END_TICK;

    public static boolean isNight(long time) {
        return SleepMath.isNight(time);
    }

    private final ConfigManager configManager;
    private final SleepGamerules gamerules;
    private final SleepCounts counts;
    private final SleepEffects effects;
    private final SkipCoordinator skip;

    private final Map<World, Set<UUID>> sleepingPlayers = new ConcurrentHashMap<>();

    public SleepManager(Onlysleep plugin, ConfigManager configManager) {
        this(plugin, configManager, new SleepGamerules.BukkitGameruleAccess());
    }

    SleepManager(Onlysleep plugin, ConfigManager configManager, SleepGamerules.GameruleAccess gameruleAccess) {
        this.configManager = configManager;
        this.gamerules = new SleepGamerules(configManager, gameruleAccess);
        this.counts = new SleepCounts(configManager, sleepingPlayers);
        this.effects = new SleepEffects(plugin, configManager);
        this.skip = new SkipCoordinator(plugin, configManager, counts, effects, sleepingPlayers);
    }

    public void applyGamerules() {
        gamerules.applyAll();
    }

    public void applyGamerule(World world) {
        gamerules.apply(world);
    }

    public void restoreGamerules() {
        gamerules.restoreAll();
    }

    public void onPlayerBedEnter(Player player) {
        World world = player.getWorld();

        if (!configManager.isWorldEnabled(world.getName())) return;

        int cooldown = skip.getRemainingCooldownSeconds(world);
        if (cooldown > 0) {
            player.sendMessage(configManager.getMessage("sleep.cooldown", Map.of("seconds", String.valueOf(cooldown))));
            return;
        }

        sleepingPlayers.computeIfAbsent(world, k -> ConcurrentHashMap.newKeySet()).add(player.getUniqueId());


        try {
            int cur = getSleepingCount(world);
            int req = getRequiredSleepingCount(world);
            com.demonzdevelopment.onlysleep.api.events.SleepStartEvent startEvent = new com.demonzdevelopment.onlysleep.api.events.SleepStartEvent(player, cur, req);
            Bukkit.getPluginManager().callEvent(startEvent);
            if (startEvent.isCancelled()) {
                Set<UUID> set = sleepingPlayers.get(world);
                if (set != null) {
                    set.remove(player.getUniqueId());
                    if (set.isEmpty()) sleepingPlayers.remove(world);
                }
                return;
            }
        } catch (Exception ignored) {}

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", SleepEffects.displayName(player));
        placeholders.put("count", String.valueOf(getSleepingCount(world)));
        placeholders.put("required", String.valueOf(getRequiredSleepingCount(world)));

        String message = configManager.getMessage("sleep.start-sleep", placeholders);
        for (Player p : world.getPlayers()) {
            p.sendMessage(message);
        }

        if (configManager.isPlaySounds()) {
            effects.playSound(world, configManager.getNightSound(),
                configManager.getNightSoundVolume(), configManager.getNightSoundPitch());
        }

        skip.checkSleepStatus(world);
    }

    public void onPlayerBedLeave(Player player) {
        depart(player, com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent.Cause.BED_LEAVE, true);
    }

    public void onPlayerQuit(Player player) {
        World world = player.getWorld();
        boolean skipActive = skip.isSkipActive(world);

        depart(player, com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent.Cause.QUIT, false);

        if (!skipActive) {
            skip.checkSleepStatus(world);
        }
    }

    private void depart(Player player, com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent.Cause cause, boolean announce) {
        World world = player.getWorld();

        Set<UUID> players = sleepingPlayers.get(world);
        if (players != null) {
            players.remove(player.getUniqueId());
            if (players.isEmpty()) {
                sleepingPlayers.remove(world);
            }
        }

        if (skip.isSkipActive(world) && skip.isSkipCompleting(world)) {
            return;
        }

        if (!skip.isSkipScheduled(world)) return;

        int required = getRequiredSleepingCount(world);
        int current = getSleepingCount(world);
        if (current >= required) return;

        if (announce) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", SleepEffects.displayName(player));
            String message = configManager.getMessage("sleep.cancelled", placeholders);
            for (Player p : world.getPlayers()) {
                p.sendMessage(message);
            }
        }

        try {
            com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent cancelEvent = new com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent(player, cause, current, required);
            Bukkit.getPluginManager().callEvent(cancelEvent);
        } catch (Exception ignored) {}

        skip.cancelSkip(world);
    }

    public boolean isSkipScheduled(World world) {
        return skip.isSkipScheduled(world);
    }

    public boolean isPlayerSleeping(Player player) {
        Set<UUID> players = sleepingPlayers.get(player.getWorld());
        return players != null && players.contains(player.getUniqueId());
    }

    public void updateSleepStatus(World world) {
        skip.updateSleepStatus(world);
    }

    public Set<UUID> getSleepingPlayers(World world) {
        Set<UUID> players = sleepingPlayers.get(world);
        return players == null ? null : Collections.unmodifiableSet(players);
    }

    public int getRequiredSleepingCount(World world) {
        return counts.getRequiredSleepingCount(world);
    }

    public int getSleepingCount(World world) {
        return counts.getSleepingCount(world);
    }

    public int getTotalPlayerCount(World world) {
        return counts.getTotalPlayerCount(world);
    }

    public int getRemainingCooldownSeconds(World world) {
        return skip.getRemainingCooldownSeconds(world);
    }

    public void cleanupWorld(World world) {
        gamerules.restore(world);
        skip.cancelSkip(world);
        skip.clearCooldown(world);
        sleepingPlayers.remove(world);
    }

    public void shutdown() {
        skip.shutdown();
        effects.shutdown();
        sleepingPlayers.clear();
    }

    public Integer getSleepingPercentageGamerule(World world) {
        return gamerules.currentValue(world);
    }

    public void forceSkipNight(World world) {
        skip.forceSkipNight(world);
    }

    void skipNightForTest(World world) {
        skip.skipNight(world);
    }

    String getSkippingPlayerNameForTest(World world) {
        return skip.skippingPlayerName(world);
    }

    void clearPhantomsForTest(World world) {
        effects.clearPhantoms(world);
    }

    ScheduledTask scheduleGradualSkipForTest(World world, long targetTime, int speed, Runnable onComplete) {
        return skip.scheduleGradualSkip(world, targetTime, speed, onComplete);
    }

    int getGradualSkipTotalStepsForTest(World world) {
        return skip.gradualSkipTotalSteps(world);
    }
}

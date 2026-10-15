package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.api.events.NightSkipEvent;
import com.demonzdevelopment.onlysleep.fabric.api.events.SleepCancelEvent;
import com.demonzdevelopment.onlysleep.fabric.api.events.SleepStartEvent;
import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import com.demonzdevelopment.onlysleep.fabric.scheduler.TaskScheduler;
import com.demonzdevelopment.onlysleep.fabric.time.LevelTime;
import com.demonzdevelopment.onlysleep.fabric.util.NightMath;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.WeatherData;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SleepManager {

    private final OnlysleepMod mod;
    private final FabricConfigManager config;
    private final TaskScheduler scheduler;
    private final LevelTime time;
    private final SleepGamerules gamerules;
    private final SleepCounts counts;
    private final SleepEffects effects;
    private final GradualSkipController gradualSkip;

    private final Map<ServerLevel, Set<UUID>> sleepingPlayers = new ConcurrentHashMap<>();
    private final Map<ServerLevel, TaskScheduler.Task> skipTasks = new ConcurrentHashMap<>();
    private final Map<ServerLevel, TaskScheduler.Task> worldBossBarTasks = new ConcurrentHashMap<>();
    private final Set<ServerLevel> activeTransitions = ConcurrentHashMap.newKeySet();
    private final Map<ServerLevel, String> skippingPlayerNames = new ConcurrentHashMap<>();

    public SleepManager(OnlysleepMod mod) {
        this.mod = mod;
        this.config = mod.config();
        this.scheduler = mod.scheduler();
        this.time = new LevelTime(mod);
        this.gamerules = new SleepGamerules(mod, config);
        this.counts = new SleepCounts(mod, config, sleepingPlayers);
        this.effects = new SleepEffects(mod, config);
        this.gradualSkip = new GradualSkipController(scheduler, this, effects, time);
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
        if (isSkipScheduled(level)) {
            player.sendSystemMessage(config.getMessage("sleep.already-skipping"));
            return;
        }

        String gamemode = player.gameMode.getGameModeForPlayer().name();
        if (config.isGameModeDisabled(gamemode)) return;
        if (gamemode.equals("CREATIVE") && config.isIgnoreCreativeMode()) return;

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

        checkSleepStatus(level);
    }

    private static final long DAWN_COMPLETE_WINDOW_TICKS = 1500;

    private boolean isMorningArrived(ServerLevel level) {
        return !NightMath.isNight(dayTimeOf(level)) && !level.isRaining() && !level.isThundering();
    }

    private long skipTargetTime() {
        return config.isResetTime() ? 0 : config.getMorningTime();
    }

    boolean isSkipCompleting(ServerLevel level, long targetTime) {
        if (isMorningArrived(level)) return true;
        return NightMath.distanceTo(dayTimeOf(level), targetTime) <= DAWN_COMPLETE_WINDOW_TICKS;
    }

    public void onBedLeave(ServerPlayer player) {
        depart(player, SleepCancelEvent.Cause.BED_LEAVE, true);
    }

    public void onQuit(ServerPlayer player) {
        ServerLevel level = player.level();
        boolean skipActive = activeTransitions.contains(level) || skipTasks.containsKey(level);

        depart(player, SleepCancelEvent.Cause.QUIT, false);

        if (!skipActive) {
            checkSleepStatus(level);
        }
    }

    private void depart(ServerPlayer player, SleepCancelEvent.Cause cause, boolean announce) {
        ServerLevel level = player.level();
        removeSleeper(level, player.getUUID());

        if ((activeTransitions.contains(level) || skipTasks.containsKey(level)) && isSkipCompleting(level, skipTargetTime())) {
            return;
        }

        if (!skipTasks.containsKey(level)) return;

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
        cancelSkip(level);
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
        return skipTasks.containsKey(level);
    }

    public boolean isPlayerSleeping(ServerPlayer player) {
        Set<UUID> players = sleepingPlayers.get(player.level());
        return players != null && players.contains(player.getUUID());
    }

    private void checkSleepStatus(ServerLevel level) {
        if (skipTasks.containsKey(level)) return;

        int required = getRequiredSleepingCount(level);
        int current = getSleepingCount(level);

        if (current >= required && required > 0) {
            scheduleSkip(level);
        }
    }

    private void scheduleSkip(ServerLevel level) {
        String playerName = getSleepingPlayerName(level);
        skippingPlayerNames.put(level, playerName);
        if (config.isShowBossBar()) {
            effects.showBossBar(level, playerName);
        }
        if (config.isShowBossBar() || config.isShowActionBar()) {
            TaskScheduler.Task uiTask = scheduler.runTimer(1L, 10L, () -> {
                if (!skipTasks.containsKey(level)) {
                    removeBossBar(level);
                    return;
                }
                updateSleepStatus(level);
            });
            worldBossBarTasks.put(level, uiTask);
        }

        TaskScheduler.Task task = scheduler.runLater(config.getSkipDelayTicks(), () -> skipNight(level));
        skipTasks.put(level, task);
    }

    void cancelSkip(ServerLevel level) {
        activeTransitions.remove(level);
        TaskScheduler.Task task = skipTasks.remove(level);
        if (task != null) task.cancel();
        skippingPlayerNames.remove(level);
        removeBossBar(level);
    }

    public void forceSkipNight(ServerLevel level) {
        if (level == null) throw new IllegalArgumentException("level cannot be null");
        skipNight(level);
    }

    private void skipNight(ServerLevel level) {
        try {
            ServerPlayer initiator = null;
            var sleeping = sleepingPlayers.get(level);
            if (sleeping != null && !sleeping.isEmpty()) initiator = level.getServer().getPlayerList().getPlayer(sleeping.iterator().next());
            NightSkipEvent ev = new NightSkipEvent(
                level,
                initiator,
                getSleepingCount(level),
                getRequiredSleepingCount(level),
                getTotalPlayerCount(level)
            );
            NightSkipEvent.EVENT.invoker().onNightSkip(ev);
            if (ev.isCancelled()) { cancelSkip(level); return; }
        } catch (RuntimeException exception) {
            mod.logger().warn("NightSkipEvent listener failed", exception);
        }

        WeatherData weather = level.getServer().getWeatherData();

        boolean clearedRain = false;
        if (config.isClearWeather() && level.isRaining() && weather.isRaining()) {
            if (config.isResetWeather()) {
                weather.setRaining(false);
                clearedRain = true;
                if (config.isResetWeatherCycle()) {
                    weather.setRainTime(Integer.MAX_VALUE);
                }
            }
        }

        boolean clearedThunder = false;
        if (config.isClearThunder() && level.isThundering() && weather.isThundering()) {
            if (config.isResetThunder()) {
                weather.setThundering(false);
                clearedThunder = true;
                if (config.isResetWeatherCycle()) {
                    weather.setThunderTime(Integer.MAX_VALUE);
                }
            }
        }

        final boolean weatherWasCleared = clearedRain || clearedThunder;

        final String playerName = getSleepingPlayerName(level);
        skippingPlayerNames.put(level, playerName);

        Runnable onSkipComplete = () -> {
            activeTransitions.remove(level);

            if (config.isPlaySounds()) {
                if (weatherWasCleared) {
                    effects.playSound(level, config.getStormSound(),
                        config.getStormSoundVolume(), config.getStormSoundPitch());
                }
                effects.playSound(level, config.getSkipSound(),
                    config.getSkipSoundVolume(), config.getSkipSoundPitch());
            }

            if (config.isShowTitle()) {
                effects.showSkipTitle(level, playerName);
            }

            scheduler.runSync(() -> effects.broadcastSkipMessages(level, playerName, weatherWasCleared));

            sleepingPlayers.remove(level);
            skipTasks.remove(level);
            removeBossBar(level);
        };

        String skipType = config.getSkipType();
        long targetTime = config.isResetTime() ? 0 : config.getMorningTime();

        switch (skipType.toLowerCase(Locale.ROOT)) {
            case "gradual" -> {
                activeTransitions.add(level);
                TaskScheduler.Task gradualTask =
                    gradualSkip.schedule(level, targetTime, config.getGradualSkipSpeedTicks(), onSkipComplete);
                if (gradualTask != null) skipTasks.put(level, gradualTask);
            }
            case "speed" -> {
                activeTransitions.add(level);
                TaskScheduler.Task speedTask =
                    gradualSkip.schedule(level, targetTime, 150, onSkipComplete);
                if (speedTask != null) skipTasks.put(level, speedTask);
            }
            default -> {
                finishSkipInstant(level, targetTime);
                onSkipComplete.run();
            }
        }
    }

    void finishSkipInstant(ServerLevel level, long targetTime) {
        if (targetTime == 0) {
            wakeFromSleep(level);
        } else {
            setDayTime(level, targetTime);
        }
        wakeUpSleepers(level);
        effects.clearPhantoms(level);
    }

    private void wakeUpSleepers(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (p.isSleeping()) {
                p.stopSleeping();
            }
        }
    }

    public void updateSleepStatus(ServerLevel level) {
        if (!skipTasks.containsKey(level)) return;

        int total = getRequiredSleepingCount(level);
        int current = getSleepingCount(level);

        effects.updateBossBar(level, current, total, skippingPlayerNames.getOrDefault(level, "Players"));
        effects.updateActionBar(level, current, total, this::isPlayerSleeping);
    }

    public Set<UUID> getSleepingPlayers(ServerLevel level) {
        Set<UUID> players = sleepingPlayers.get(level);
        return players == null ? null : Set.copyOf(players);
    }

    private String getSleepingPlayerName(ServerLevel level) {
        Set<UUID> players = sleepingPlayers.get(level);
        if (players != null && !players.isEmpty()) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(players.iterator().next());
            if (p != null) return p.getName().getString();
        }
        return "Unknown";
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

    private void removeBossBar(ServerLevel level) {
        effects.removeBossBar(level);

        TaskScheduler.Task task = worldBossBarTasks.remove(level);
        if (task != null) task.cancel();
    }

    public void cleanupWorld(ServerLevel level) {
        gamerules.restore(level);
        cancelSkip(level);
        skippingPlayerNames.remove(level);
        sleepingPlayers.remove(level);
        removeBossBar(level);
    }

    public void shutdown() {
        skipTasks.values().forEach(TaskScheduler.Task::cancel);
        skipTasks.clear();

        worldBossBarTasks.values().forEach(TaskScheduler.Task::cancel);
        worldBossBarTasks.clear();

        effects.shutdown();

        sleepingPlayers.clear();
        activeTransitions.clear();
        skippingPlayerNames.clear();
        gamerules.clear();
    }

    public static String worldKey(ServerLevel level) {
        return level.dimension().identifier().toString();
    }
}

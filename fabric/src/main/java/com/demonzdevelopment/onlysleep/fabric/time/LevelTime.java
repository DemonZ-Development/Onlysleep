package com.demonzdevelopment.onlysleep.fabric.time;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.util.NightMath;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

public final class LevelTime {

    public static final int DAY_LENGTH = 24000;

    private final OnlysleepMod mod;

    public LevelTime(OnlysleepMod mod) {
        this.mod = mod;
    }

    public long dayTimeOf(ServerLevel level) {
        try {
            long total = getTotalTicks(level, overworldClock(level));
            return Math.floorMod(total, DAY_LENGTH);
        } catch (Exception e) {
            return 18000L;
        }
    }

    public void setDayTime(ServerLevel level, long targetTickOfDay) {
        try {
            ServerClockManager clocks = (ServerClockManager) level.clockManager();
            Holder<WorldClock> clock = overworldClock(level);
            long total = getTotalTicks(level, clock);
            long currentPos = Math.floorMod(total, DAY_LENGTH);
            long delta = NightMath.distanceTo(currentPos, targetTickOfDay);
            clocks.addTicks(clock, (int) Math.min(Integer.MAX_VALUE, delta));
        } catch (Exception e) {
            mod.logger().warn("Failed to set time: {}", e.getMessage());
        }
    }

    public void wakeFromSleep(ServerLevel level) {
        try {
            ServerClockManager clocks = (ServerClockManager) level.clockManager();
            clocks.moveToTimeMarker(overworldClock(level), ClockTimeMarkers.WAKE_UP_FROM_SLEEP);
        } catch (Exception e) {
            setDayTime(level, 0);
        }
    }

    private Holder<WorldClock> overworldClock(ServerLevel anyLevel) {
        return anyLevel.getServer().registryAccess()
            .lookupOrThrow(Registries.WORLD_CLOCK)
            .getOrThrow(WorldClocks.OVERWORLD);
    }

    private long getTotalTicks(ServerLevel level, Holder<WorldClock> clock) {
        try {
            var instance = level.clockManager().getInstance(clock);
            if (instance != null) {
                return instance.totalTicks();
            }
        } catch (Throwable ignored) {}
        try {
            var clockManager = level.clockManager();
            var method = clockManager.getClass().getMethod("getTotalTicks", Holder.class);
            return (long) method.invoke(clockManager, clock);
        } catch (Throwable ignored) {}
        return 0L;
    }
}

package com.demonzdevelopment.onlysleep.fabric.util;

import com.demonzdevelopment.onlysleep.common.SleepMath;

public final class NightMath {

    public static final long NIGHT_START_TICK = SleepMath.NIGHT_START_TICK;
    public static final long NIGHT_END_TICK = SleepMath.NIGHT_END_TICK;

    private NightMath() {}

    public static boolean isNight(long time) {
        return SleepMath.isNight(time);
    }

    public static int requiredSleepers(int total, int percentage) {
        return SleepMath.requiredSleepers(total, percentage);
    }

    public static long distanceTo(long from, long target) {
        return SleepMath.distanceTo(from, target);
    }

    public static int gradualSteps(long distance, int speedPerStep) {
        return SleepMath.gradualSteps(distance, speedPerStep);
    }

    public static String progressBar(double current, double max, String symbol, int length) {
        return SleepMath.progressBar(current, max, symbol, length);
    }
}

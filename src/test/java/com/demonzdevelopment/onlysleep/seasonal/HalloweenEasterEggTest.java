package com.demonzdevelopment.onlysleep.seasonal;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class HalloweenEasterEggTest {
    private static final String ORANGE_BOLD = "\u001B[1;38;5;208m";
    private static final String PURPLE_BOLD = "\u001B[1;35m";
    private static final String NUMBER_BOLD = "\u001B[1;38;5;220m";
    private static final String RESET = "\u001B[0m";
    private static final String GREETING = "&6&lHappy &c&lHalloween&6&l!&r";

    private static String countdown(int days) {
        return PURPLE_BOLD + "Halloween in " + RESET
            + NUMBER_BOLD + days + (days == 1 ? " day" : " days") + RESET
            + PURPLE_BOLD + "!" + RESET;
    }

    @Test
    void startupCountdownAndHolidayAreLimitedToOctober() {
        String[][] cases = {
            {"2026-09-30T12:00:00Z", ""},
            {"2026-10-01T12:00:00Z", countdown(30)},
            {"2026-10-02T12:00:00Z", countdown(29)},
            {"2026-10-30T12:00:00Z", countdown(1)},
            {"2026-10-31T12:00:00Z", ORANGE_BOLD + "Happy Halloween!" + RESET},
            {"2026-11-01T12:00:00Z", ""},
            {"2028-10-31T12:00:00Z", ORANGE_BOLD + "Happy Halloween!" + RESET}
        };
        for (String[] example : cases) {
            try (Fixture f = new Fixture(example[0], "UTC")) {
                f.egg.start();
                assertEquals(example[1].isEmpty() ? List.of() : List.of(example[1]), f.console);
            }
        }
    }

    @Test
    void identicalInstantUsesEachServersLocalCalendar() {
        try (Fixture india = new Fixture("2026-10-30T20:00:00Z", "Asia/Kolkata");
             Fixture california = new Fixture("2026-10-30T20:00:00Z", "America/Los_Angeles")) {
            india.egg.start();
            california.egg.start();
            assertEquals(List.of(ORANGE_BOLD + "Happy Halloween!" + RESET), india.console);
            assertEquals(List.of(countdown(1)), california.console);
        }
    }

    @Test
    void quietChecksRepeatEverySevenWallClockHours() {
        try (Fixture f = new Fixture("2026-10-01T12:00:00Z", "UTC")) {
            f.egg.start();
            assertEquals(TimeUnit.HOURS.toMillis(7), f.scheduler.periodMillis);
            assertEquals(TimeUnit.HOURS.toMillis(7), f.scheduler.initialDelayMillis);
            f.clock.instant = Instant.parse("2026-10-02T12:00:00Z");
            f.scheduler.periodic.run();
            assertEquals(List.of(countdown(30)), f.console);
            assertEquals(0, f.notifications.get());
        }
    }

    @Test
    void localMidnightGreetsWithoutWaitingForTheNextPeriodicCheck() {
        try (Fixture f = new Fixture("2026-10-30T18:29:30Z", "Asia/Kolkata")) {
            f.egg.start();
            assertEquals(30_000, f.scheduler.midnightDelayMillis);
            f.clock.instant = Instant.parse("2026-10-30T18:30:00Z");
            f.scheduler.midnight.run();
            f.scheduler.periodic.run();
            assertEquals(List.of(countdown(1), ORANGE_BOLD + "Happy Halloween!" + RESET), f.console);
            assertEquals(2, f.notifications.get());
        }
    }

    @Test
    void daylightSavingChangeIsIncludedInTheMidnightDelay() {
        try (Fixture f = new Fixture("2026-10-24T22:00:00Z", "Europe/Berlin")) {
            f.egg.start();
            assertEquals(TimeUnit.HOURS.toMillis(145), f.scheduler.midnightDelayMillis);
        }
    }

    @Test
    void lateJoiningPlayersAreGreetedOncePerYear() {
        try (Fixture f = new Fixture("2026-10-30T12:00:00Z", "UTC")) {
            UUID player = UUID.randomUUID();
            List<String> messages = new ArrayList<>();
            f.egg.start();
            f.egg.greetPlayer(player, messages::add);
            assertTrue(messages.isEmpty());
            f.clock.instant = Instant.parse("2026-10-31T12:00:00Z");
            f.scheduler.periodic.run();
            f.egg.greetPlayer(player, messages::add);
            f.egg.greetPlayer(player, messages::add);
            assertEquals(List.of(GREETING), messages);
            f.clock.instant = Instant.parse("2027-10-31T12:00:00Z");
            f.scheduler.periodic.run();
            f.egg.greetPlayer(player, messages::add);
            assertEquals(List.of(GREETING, GREETING), messages);
        }
    }

    @Test
    void closingStopsBackgroundChecksAndQueuedPlayerGreetings() {
        try (Fixture f = new Fixture("2026-10-30T12:00:00Z", "UTC")) {
            f.egg.start();
            f.egg.close();
            f.clock.instant = Instant.parse("2026-10-31T12:00:00Z");
            f.scheduler.periodic.run();
            f.egg.greetPlayer(UUID.randomUUID(), ignored -> fail("Greeting after shutdown"));
            assertTrue(f.scheduler.isShutdown());
            assertEquals(List.of(countdown(1)), f.console);
            assertEquals(0, f.notifications.get());
        }
    }

    private static final class Fixture implements AutoCloseable {
        final MutableClock clock;
        final RecordingScheduler scheduler = new RecordingScheduler();
        final List<String> console = new ArrayList<>();
        final AtomicInteger notifications = new AtomicInteger();
        final HalloweenEasterEgg egg;

        Fixture(String instant, String zone) {
            clock = new MutableClock(Instant.parse(instant), ZoneId.of(zone));
            egg = new HalloweenEasterEgg(clock, scheduler, console::add, notifications::incrementAndGet);
        }

        @Override public void close() { egg.close(); }
    }

    private static final class MutableClock extends Clock {
        Instant instant;
        final ZoneId zone;
        MutableClock(Instant instant, ZoneId zone) { this.instant = instant; this.zone = zone; }
        @Override public Instant instant() { return instant; }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant, zone); }
    }

    private static final class RecordingScheduler extends ScheduledThreadPoolExecutor {
        Runnable periodic;
        Runnable midnight;
        long initialDelayMillis;
        long periodMillis;
        long midnightDelayMillis;

        RecordingScheduler() { super(1); }

        @Override
        public ScheduledFuture<?> scheduleWithFixedDelay(Runnable task, long initial, long delay, TimeUnit unit) {
            periodic = task;
            initialDelayMillis = unit.toMillis(initial);
            periodMillis = unit.toMillis(delay);
            return super.scheduleWithFixedDelay(task, 365, 365, TimeUnit.DAYS);
        }

        @Override
        public ScheduledFuture<?> schedule(Runnable task, long delay, TimeUnit unit) {
            midnight = task;
            midnightDelayMillis = unit.toMillis(delay);
            return super.schedule(task, 365, TimeUnit.DAYS);
        }
    }
}

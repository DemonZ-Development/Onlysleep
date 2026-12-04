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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WinterEasterEggTest {

    private static final String RESET = "\u001B[0m";
    private static final String GREEN_BOLD = "\u001B[1;32m";
    private static final String RED_BOLD = "\u001B[1;31m";
    private static final String AQUA_BOLD = "\u001B[1;36m";
    private static final String NUMBER_BOLD = "\u001B[1;38;5;220m";

    private static final String CHRISTMAS_GREETING = "&c&lMerry &a&lChristmas&f&l!&r";
    private static final String NEW_YEAR_GREETING = "&e&lHappy &b&lNew Year&e&l!&r";

    private static String countdown(String label, String color, int days) {
        return color + label + RESET + NUMBER_BOLD + days + (days == 1 ? " day" : " days") + RESET + color + "!" + RESET;
    }

    @Test
    void decemberAndNewYearWindowBehavesCorrectly() {
        String[][] cases = {
            {"2026-11-30T12:00:00Z", ""},
            {"2026-12-04T12:00:00Z", countdown("Christmas in ", GREEN_BOLD, 21)},
            {"2026-12-24T12:00:00Z", countdown("Christmas in ", GREEN_BOLD, 1)},
            {"2026-12-25T12:00:00Z", RED_BOLD + "Merry " + GREEN_BOLD + "Christmas!" + RESET},
            {"2026-12-26T12:00:00Z", countdown("New Year in ", AQUA_BOLD, 6)},
            {"2026-12-31T12:00:00Z", countdown("New Year in ", AQUA_BOLD, 1)},
            {"2027-01-01T12:00:00Z", AQUA_BOLD + "Happy New Year!" + RESET},
            {"2027-01-02T12:00:00Z", ""}
        };
        for (String[] example : cases) {
            try (Fixture f = new Fixture(example[0], "UTC")) {
                f.egg.start();
                assertEquals(example[1].isEmpty() ? List.of() : List.of(example[1]), f.console);
            }
        }
    }

    @Test
    void greetsPlayersOncePerHoliday() {
        try (Fixture f = new Fixture("2026-12-24T12:00:00Z", "UTC")) {
            UUID player = UUID.randomUUID();
            List<String> messages = new ArrayList<>();
            f.egg.start();
            f.egg.greetPlayer(player, messages::add);
            assertTrue(messages.isEmpty());

            f.clock.instant = Instant.parse("2026-12-25T12:00:00Z");
            f.scheduler.periodic.run();
            f.egg.greetPlayer(player, messages::add);
            f.egg.greetPlayer(player, messages::add);
            assertEquals(List.of(CHRISTMAS_GREETING), messages);

            f.clock.instant = Instant.parse("2027-01-01T12:00:00Z");
            f.scheduler.periodic.run();
            f.egg.greetPlayer(player, messages::add);
            f.egg.greetPlayer(player, messages::add);
            assertEquals(List.of(CHRISTMAS_GREETING, NEW_YEAR_GREETING), messages);
        }
    }

    private static final class Fixture implements AutoCloseable {
        final MutableClock clock;
        final RecordingScheduler scheduler = new RecordingScheduler();
        final List<String> console = new ArrayList<>();
        final AtomicInteger notifications = new AtomicInteger();
        final WinterEasterEgg egg;

        Fixture(String instant, String zone) {
            clock = new MutableClock(Instant.parse(instant), ZoneId.of(zone));
            egg = new WinterEasterEgg(clock, scheduler, console::add, notifications::incrementAndGet);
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
        RecordingScheduler() { super(1); }

        @Override
        public ScheduledFuture<?> scheduleWithFixedDelay(Runnable task, long initial, long delay, TimeUnit unit) {
            periodic = task;
            return super.scheduleWithFixedDelay(task, 365, 365, TimeUnit.DAYS);
        }

        @Override
        public ScheduledFuture<?> schedule(Runnable task, long delay, TimeUnit unit) {
            return super.schedule(task, 365, TimeUnit.DAYS);
        }
    }
}

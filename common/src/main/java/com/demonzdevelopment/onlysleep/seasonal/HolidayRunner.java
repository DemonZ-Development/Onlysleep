package com.demonzdevelopment.onlysleep.seasonal;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

final class HolidayRunner implements AutoCloseable {

    interface HolidaySpec {
        boolean isActiveWindow(LocalDate today);
        LocalDate targetDateFor(LocalDate today);
        LocalDate nextOccurrenceAfter(LocalDate today);
        String countdownConsole(LocalDate today, int days);
        String dayConsole(LocalDate today);
        String dayChat(LocalDate today);
        String errorPrefix();
    }

    private final Clock clock;
    private final ScheduledExecutorService executor;
    private final Consumer<String> console;
    private final Runnable notifyOperators;
    private final HolidaySpec spec;
    private final Set<UUID> greetedPlayers = new HashSet<>();
    private ScheduledFuture<?> midnightTask;
    private boolean running;
    private boolean closed;
    private int announcedKey = -1;
    private int greetedKey = -1;

    HolidayRunner(String threadName, Consumer<String> console, Runnable notifyOperators, HolidaySpec spec) {
        this(Clock.systemDefaultZone(), Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, threadName);
            thread.setDaemon(true);
            return thread;
        }), console, notifyOperators, spec);
    }

    HolidayRunner(Clock clock, ScheduledExecutorService executor,
                  Consumer<String> console, Runnable notifyOperators, HolidaySpec spec) {
        this.clock = clock;
        this.executor = executor;
        this.console = console;
        this.notifyOperators = notifyOperators;
        this.spec = spec;
    }

    synchronized void start() {
        if (running || closed) return;
        running = true;
        checkDate(true);
        executor.scheduleWithFixedDelay(() -> checkDate(false), 7, 7, TimeUnit.HOURS);
    }

    private synchronized void checkDate(boolean startup) {
        if (!running) return;
        LocalDate today = LocalDate.now(clock);
        if (spec.isActiveWindow(today)) {
            LocalDate target = spec.targetDateFor(today);
            int days = (int) ChronoUnit.DAYS.between(today, target);
            int key = eventKey(target);
            if (days == 0) {
                if (announcedKey != key) {
                    announcedKey = key;
                    console.accept(spec.dayConsole(today));
                }
                try {
                    notifyOperators.run();
                } catch (RuntimeException failure) {
                    console.accept(spec.errorPrefix() + failure.getMessage());
                }
            } else if (startup && days > 0) {
                console.accept(spec.countdownConsole(today, days));
            }
        }
        scheduleMidnight(today);
    }

    private void scheduleMidnight(LocalDate today) {
        if (midnightTask != null) midnightTask.cancel(false);
        ZonedDateTime now = ZonedDateTime.now(clock);
        LocalDate nextDate = spec.nextOccurrenceAfter(today);
        ZonedDateTime midnight = nextDate.atStartOfDay(clock.getZone());
        if (!midnight.isAfter(now)) {
            midnight = spec.nextOccurrenceAfter(today.plusDays(1)).atStartOfDay(clock.getZone());
        }
        long delay = Math.max(1, Duration.between(now, midnight).toMillis());
        midnightTask = executor.schedule(() -> checkDate(false), delay, TimeUnit.MILLISECONDS);
    }

    synchronized void greetPlayer(UUID playerId, Consumer<String> sendMessage) {
        if (!running) return;
        LocalDate today = LocalDate.now(clock);
        if (!spec.isActiveWindow(today)) return;
        LocalDate target = spec.targetDateFor(today);
        if (!today.equals(target)) return;
        int key = eventKey(target);
        if (greetedKey != key) {
            greetedKey = key;
            greetedPlayers.clear();
        }
        if (greetedPlayers.contains(playerId)) return;
        sendMessage.accept(spec.dayChat(today));
        greetedPlayers.add(playerId);
    }

    private static int eventKey(LocalDate target) {
        return target.getYear() * 10000 + target.getMonthValue() * 100 + target.getDayOfMonth();
    }

    @Override
    public synchronized void close() {
        running = false;
        closed = true;
        executor.shutdownNow();
        greetedPlayers.clear();
    }
}

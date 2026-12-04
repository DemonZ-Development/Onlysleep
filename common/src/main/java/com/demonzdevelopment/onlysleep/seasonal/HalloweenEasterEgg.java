package com.demonzdevelopment.onlysleep.seasonal;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

public final class HalloweenEasterEgg implements AutoCloseable {

    private static final String RESET = "\u001B[0m";
    private static final String ORANGE_BOLD = "\u001B[1;38;5;208m";
    private static final String PURPLE_BOLD = "\u001B[1;35m";
    private static final String NUMBER_BOLD = "\u001B[1;38;5;220m";

    private static final String GREETING = "&6&lHappy &c&lHalloween&6&l!&r";

    private final HolidayRunner runner;

    public HalloweenEasterEgg(String name, Consumer<String> console, Runnable notifyOperators) {
        this.runner = new HolidayRunner(name + "-Halloween", console, notifyOperators, spec());
    }

    HalloweenEasterEgg(Clock clock, ScheduledExecutorService executor,
                      Consumer<String> console, Runnable notifyOperators) {
        this.runner = new HolidayRunner(clock, executor, console, notifyOperators, spec());
    }

    private static HolidayRunner.HolidaySpec spec() {
        return new HolidayRunner.HolidaySpec() {
            @Override
            public boolean isActiveWindow(LocalDate today) {
                return today.getMonth() == Month.OCTOBER;
            }

            @Override
            public LocalDate targetDateFor(LocalDate today) {
                return LocalDate.of(today.getYear(), Month.OCTOBER, 31);
            }

            @Override
            public LocalDate nextOccurrenceAfter(LocalDate today) {
                LocalDate thisYear = LocalDate.of(today.getYear(), Month.OCTOBER, 31);
                return today.isBefore(thisYear) ? thisYear : LocalDate.of(today.getYear() + 1, Month.OCTOBER, 31);
            }

            @Override
            public String countdownConsole(LocalDate today, int days) {
                return PURPLE_BOLD + "Halloween in " + RESET
                    + NUMBER_BOLD + days + (days == 1 ? " day" : " days") + RESET
                    + PURPLE_BOLD + "!" + RESET;
            }

            @Override
            public String dayConsole(LocalDate today) {
                return ORANGE_BOLD + "Happy Halloween!" + RESET;
            }

            @Override
            public String dayChat(LocalDate today) {
                return GREETING;
            }

            @Override
            public String errorPrefix() {
                return "Could not deliver Halloween greeting: ";
            }
        };
    }

    public void start() {
        runner.start();
    }

    public void greetPlayer(UUID playerId, Consumer<String> sendMessage) {
        runner.greetPlayer(playerId, sendMessage);
    }

    @Override
    public void close() {
        runner.close();
    }
}

package com.demonzdevelopment.onlysleep.seasonal;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

public final class WinterEasterEgg implements AutoCloseable {

    private static final String RESET = "\u001B[0m";
    private static final String GREEN_BOLD = "\u001B[1;32m";
    private static final String RED_BOLD = "\u001B[1;31m";
    private static final String AQUA_BOLD = "\u001B[1;36m";
    private static final String NUMBER_BOLD = "\u001B[1;38;5;220m";

    private static final String CHRISTMAS_GREETING = "&c&lMerry &a&lChristmas&f&l!&r";
    private static final String NEW_YEAR_GREETING = "&e&lHappy &b&lNew Year&e&l!&r";

    private final HolidayRunner runner;

    public WinterEasterEgg(String name, Consumer<String> console, Runnable notifyOperators) {
        this.runner = new HolidayRunner(name + "-Winter", console, notifyOperators, spec());
    }

    WinterEasterEgg(Clock clock, ScheduledExecutorService executor,
                    Consumer<String> console, Runnable notifyOperators) {
        this.runner = new HolidayRunner(clock, executor, console, notifyOperators, spec());
    }

    private static HolidayRunner.HolidaySpec spec() {
        return new HolidayRunner.HolidaySpec() {
            @Override
            public boolean isActiveWindow(LocalDate today) {
                return today.getMonth() == Month.DECEMBER
                    || (today.getMonth() == Month.JANUARY && today.getDayOfMonth() == 1);
            }

            @Override
            public LocalDate targetDateFor(LocalDate today) {
                if (today.getMonth() == Month.JANUARY && today.getDayOfMonth() == 1) {
                    return today;
                }
                if (today.getDayOfMonth() <= 25) {
                    return LocalDate.of(today.getYear(), Month.DECEMBER, 25);
                }
                return LocalDate.of(today.getYear() + 1, Month.JANUARY, 1);
            }

            @Override
            public LocalDate nextOccurrenceAfter(LocalDate today) {
                LocalDate xmas = LocalDate.of(today.getYear(), Month.DECEMBER, 25);
                return today.isBefore(xmas) ? xmas : LocalDate.of(today.getYear() + 1, Month.JANUARY, 1);
            }

            @Override
            public String countdownConsole(LocalDate today, int days) {
                String label = today.getMonth() == Month.DECEMBER && today.getDayOfMonth() <= 25
                    ? "Christmas in "
                    : "New Year in ";
                String prefixColor = today.getMonth() == Month.DECEMBER && today.getDayOfMonth() <= 25
                    ? GREEN_BOLD
                    : AQUA_BOLD;
                return prefixColor + label + RESET
                    + NUMBER_BOLD + days + (days == 1 ? " day" : " days") + RESET
                    + prefixColor + "!" + RESET;
            }

            @Override
            public String dayConsole(LocalDate today) {
                if (today.getMonth() == Month.JANUARY) {
                    return AQUA_BOLD + "Happy New Year!" + RESET;
                }
                return RED_BOLD + "Merry " + GREEN_BOLD + "Christmas!" + RESET;
            }

            @Override
            public String dayChat(LocalDate today) {
                return today.getMonth() == Month.JANUARY ? NEW_YEAR_GREETING : CHRISTMAS_GREETING;
            }

            @Override
            public String errorPrefix() {
                return "Could not deliver holiday greeting: ";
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

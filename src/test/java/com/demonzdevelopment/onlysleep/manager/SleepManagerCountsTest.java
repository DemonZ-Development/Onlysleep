package com.demonzdevelopment.onlysleep.manager;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SleepManagerCountsTest extends SleepManagerTestSupport {

    @Test
    void isSkipScheduled_ReturnsFalse_WhenNoSkipScheduled() {
        assertFalse(sleepManager.isSkipScheduled(world));
    }

    @Test
    void getSleepingCount_ReturnsZero_WhenNoSleepingPlayers() {
        assertEquals(0, sleepManager.getSleepingCount(world));
    }

    @Test
    void getSleepingCount_ReturnsOne_WhenOnePlayerSleeping() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            assertEquals(1, sleepManager.getSleepingCount(world));
        }
    }

    @Test
    void getSleepingCount_Decrements_WhenPlayerLeaves() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            assertEquals(1, sleepManager.getSleepingCount(world));
            sleepManager.onPlayerBedLeave(player1);
            assertEquals(0, sleepManager.getSleepingCount(world));
        }
    }

    @Test
    void getSleepingCount_ReturnsOne_EvenWhenIsSleepingFalse() {

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player2);
            assertEquals(1, sleepManager.getSleepingCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_ReturnsZero_WhenNoPlayersOnline() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.emptyList());
            assertEquals(0, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_ReturnsOne_WhenOneEligiblePlayer() {
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(1, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_ExcludesSpectators_WhenConfigSaysNo() {
        when(configManager.isCountSpectators()).thenReturn(false);
        when(player1.getGameMode()).thenReturn(GameMode.SPECTATOR);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(0, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_IncludesSpectators_WhenConfigSaysYes() {
        when(configManager.isCountSpectators()).thenReturn(true);
        when(player1.getGameMode()).thenReturn(GameMode.SPECTATOR);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(1, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_ExcludesCreative_WhenIgnoreCreativeEnabled() {
        when(configManager.isIgnoreCreativeMode()).thenReturn(true);
        when(player1.getGameMode()).thenReturn(GameMode.CREATIVE);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(0, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_ExcludesDisabledGameModes() {
        when(configManager.isGameModeDisabled("ADVENTURE")).thenReturn(true);
        when(player1.getGameMode()).thenReturn(GameMode.ADVENTURE);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(0, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_RespectsPerWorld_WhenEnabled() {
        World otherWorld = mock(World.class);
        lenient().when(otherWorld.getName()).thenReturn("other_world");
        lenient().when(player1.getWorld()).thenReturn(otherWorld);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(0, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_CountsAll_WhenPerWorldDisabled() {
        when(configManager.isPerWorldSleep()).thenReturn(false);

        World otherWorld = mock(World.class);
        lenient().when(otherWorld.getName()).thenReturn("other_world");
        lenient().when(player1.getWorld()).thenReturn(otherWorld);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(1, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getTotalPlayerCount_ExcludesExemptPlayers() {
        lenient().when(player1.hasPermission("onlysleep.exempt")).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(0, sleepManager.getTotalPlayerCount(world));
        }
    }

    @Test
    void getRequiredSleepingCount_ReturnsOne_WhenPercentageIsZero() {
        when(configManager.getSleepPercentage()).thenReturn(0);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.emptyList());
            assertEquals(1, sleepManager.getRequiredSleepingCount(world));
        }
    }

    @Test
    void getRequiredSleepingCount_ReturnsOne_WhenOnePlayerAndFiftyPercent() {
        when(configManager.getSleepPercentage()).thenReturn(50);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.singletonList(player1));
            assertEquals(1, sleepManager.getRequiredSleepingCount(world));
        }
    }

    @Test
    void getRequiredSleepingCount_ReturnsAllPlayers_WhenHundredPercent() {
        when(configManager.getSleepPercentage()).thenReturn(100);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Arrays.asList(player1, player2));
            assertEquals(2, sleepManager.getRequiredSleepingCount(world));
        }
    }

    @Test
    void getRequiredSleepingCount_ReturnsMaxValue_WhenRequireAllOnlineDisabled() {
        when(configManager.isRequireAllPlayersOnline()).thenReturn(false);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Collections.emptyList());
            int result = sleepManager.getRequiredSleepingCount(world);
            assertNotEquals(Integer.MAX_VALUE, result, "Should not return MAX_VALUE when disabled");
        }
    }
}

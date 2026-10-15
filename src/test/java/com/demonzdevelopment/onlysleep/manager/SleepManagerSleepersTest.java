package com.demonzdevelopment.onlysleep.manager;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SleepManagerSleepersTest extends SleepManagerTestSupport {

    @Test
    void isPlayerSleeping_ReturnsFalse_WhenPlayerNotSleeping() {
        assertFalse(sleepManager.isPlayerSleeping(player1));
    }

    @Test
    void isPlayerSleeping_ReturnsTrue_AfterBedEnter() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            assertTrue(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void isPlayerSleeping_ReturnsFalse_AfterBedLeave() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.onPlayerBedLeave(player1);
            assertFalse(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void isPlayerSleeping_ReturnsFalse_AfterQuit() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.onPlayerQuit(player1);
            assertFalse(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void onPlayerBedEnter_AddsPlayerToSleepingSet() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            assertTrue(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void onPlayerBedEnter_IgnoresDisabledWorld() {
        when(configManager.isWorldEnabled("world")).thenReturn(false);
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            assertFalse(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void onPlayerBedLeave_RemovesPlayerFromSleepingSet() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.onPlayerBedLeave(player1);
            assertFalse(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void onPlayerBedLeave_DoesNotThrow_WhenPlayerNotInBed() {
        assertDoesNotThrow(() -> sleepManager.onPlayerBedLeave(player1));
    }

    @Test
    void onPlayerQuit_DoesNotThrow_WhenPlayerNotSleeping() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            assertDoesNotThrow(() -> sleepManager.onPlayerQuit(player1));
        }
    }

    @Test
    void onPlayerQuit_RemovesSleepingPlayer() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.onPlayerQuit(player1);
            assertFalse(sleepManager.isPlayerSleeping(player1));
        }
    }

    @Test
    void shutdown_ClearsAllState() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.shutdown();
            assertFalse(sleepManager.isPlayerSleeping(player1));
            assertFalse(sleepManager.isSkipScheduled(world));
        }
    }

    @Test
    void shutdown_CanBeCalledMultipleTimes() {
        sleepManager.shutdown();
        assertDoesNotThrow(() -> sleepManager.shutdown());
    }

    @Test
    void getSleepingPlayers_ReturnsNull_WhenNoneSleeping() {
        assertNull(sleepManager.getSleepingPlayers(world));
    }

    @Test
    void getSleepingPlayers_ReturnsSet_AfterSleeping() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            Set<UUID> sleeping = sleepManager.getSleepingPlayers(world);
            assertNotNull(sleeping);
            assertTrue(sleeping.contains(uuid1));
        }
    }

    @Test
    void multipleWorlds_TrackSeparately() {
        World world2 = mock(World.class);
        lenient().when(world2.getName()).thenReturn("world2");

        Player playerInWorld2 = mock(Player.class);
        UUID uuid3 = UUID.randomUUID();
        lenient().when(playerInWorld2.getUniqueId()).thenReturn(uuid3);
        lenient().when(playerInWorld2.getWorld()).thenReturn(world2);
        lenient().when(playerInWorld2.isOnline()).thenReturn(true);
        lenient().when(playerInWorld2.isSleeping()).thenReturn(true);
        lenient().when(playerInWorld2.displayName()).thenReturn(Component.text("Player3"));

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(uuid1)).thenReturn(player1);
            bukkit.when(() -> Bukkit.getPlayer(uuid3)).thenReturn(playerInWorld2);
            bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Arrays.asList(player1, playerInWorld2));
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);

            sleepManager.onPlayerBedEnter(player1);
            sleepManager.onPlayerBedEnter(playerInWorld2);

            assertTrue(sleepManager.isPlayerSleeping(player1));
            assertTrue(sleepManager.isPlayerSleeping(playerInWorld2));
            assertEquals(1, sleepManager.getSleepingCount(world));
            assertEquals(1, sleepManager.getSleepingCount(world2));
        }
    }

    @Test
    void samePlayer_CanEnterAndLeaveMultipleTimes() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.onPlayerBedLeave(player1);
            assertFalse(sleepManager.isPlayerSleeping(player1));

            sleepManager.onPlayerBedEnter(player1);
            assertTrue(sleepManager.isPlayerSleeping(player1));
        }
    }
}

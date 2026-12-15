package com.demonzdevelopment.onlysleep.util;

import com.demonzdevelopment.onlysleep.Onlysleep;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchedulerAdapterFoliaTest {

    private Onlysleep plugin;

    @BeforeEach
    void setUp() throws Exception {
        plugin = mock(Onlysleep.class);
        lenient().when(plugin.isEnabled()).thenReturn(true);
        setFoliaFlag(Boolean.TRUE);
    }

    @AfterEach
    void tearDown() throws Exception {
        setFoliaFlag(null);
    }

    private static void setFoliaFlag(Boolean value) throws Exception {
        Field foliaField = PlatformAdapter.class.getDeclaredField("folia");
        foliaField.setAccessible(true);
        foliaField.set(null, value);
        Field platformField = PlatformAdapter.class.getDeclaredField("platform");
        platformField.setAccessible(true);
        platformField.set(null, null);
    }

    @Test
    void foliaGlobalTimerClampsZeroInitialDelayAndCancelsTask() {
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        ScheduledTask foliaTask = mock(ScheduledTask.class);
        when(foliaTask.isCancelled()).thenReturn(false, true);
        when(globalScheduler.runAtFixedRate(eq(plugin), any(), eq(1L), eq(10L))).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(foliaTask);
            return foliaTask;
        });

        AtomicBoolean ran = new AtomicBoolean(false);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);

            SchedulerAdapter.ScheduledTask task =
                SchedulerAdapter.runGlobalTaskTimer(plugin, () -> ran.set(true), 0L, 10L);

            assertTrue(ran.get());
            verify(globalScheduler).runAtFixedRate(eq(plugin), any(), eq(1L), eq(10L));
            assertFalse(task.isCancelled());
            task.cancel();
            verify(foliaTask).cancel();
            assertTrue(task.isCancelled());
        }
    }

    @Test
    void foliaRegionTaskUsesSpawnChunkAndClampsZeroDelay() {
        RegionScheduler regionScheduler = mock(RegionScheduler.class);
        World world = mock(World.class);
        Location spawn = new Location(world, 32, 64, -48);
        when(world.getSpawnLocation()).thenReturn(spawn);

        ScheduledTask foliaTask = mock(ScheduledTask.class);
        when(regionScheduler.runAtFixedRate(eq(plugin), eq(world), eq(2), eq(-3), any(), eq(1L), eq(5L)))
            .thenReturn(foliaTask);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getRegionScheduler).thenReturn(regionScheduler);

            SchedulerAdapter.runTaskTimer(plugin, world, () -> {}, 0L, 5L);

            verify(regionScheduler).runAtFixedRate(eq(plugin), eq(world), eq(2), eq(-3), any(), eq(1L), eq(5L));
        }
    }

    @Test
    void executeGlobalRunsInlineOnlyOnGlobalTickThread() {
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        when(globalScheduler.run(eq(plugin), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);

            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(true);
            AtomicBoolean inlineRan = new AtomicBoolean(false);
            SchedulerAdapter.executeGlobal(plugin, () -> inlineRan.set(true));
            assertTrue(inlineRan.get());
            verify(globalScheduler, never()).run(any(), any());

            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(false);
            AtomicBoolean queuedRan = new AtomicBoolean(false);
            SchedulerAdapter.executeGlobal(plugin, () -> queuedRan.set(true));
            assertTrue(queuedRan.get());
            verify(globalScheduler).run(eq(plugin), any());
        }
    }

    @Test
    void executeEntityAndCommandReplyUseEntitySchedulerWhenOffRegion() {
        Player player = mock(Player.class);
        EntityScheduler entityScheduler = mock(EntityScheduler.class);
        when(player.getScheduler()).thenReturn(entityScheduler);
        when(entityScheduler.run(eq(plugin), any(), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });

        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        when(globalScheduler.run(eq(plugin), any())).thenReturn(mock(ScheduledTask.class));

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);

            bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(player)).thenReturn(true);
            AtomicBoolean ownedRan = new AtomicBoolean(false);
            SchedulerAdapter.executeEntity(plugin, player, () -> ownedRan.set(true));
            assertTrue(ownedRan.get());
            verify(entityScheduler, never()).run(any(), any(), any());

            bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(player)).thenReturn(false);
            AtomicBoolean offRegionRan = new AtomicBoolean(false);
            SchedulerAdapter.executeEntity(plugin, player, () -> offRegionRan.set(true));
            assertTrue(offRegionRan.get());
            verify(entityScheduler).run(eq(plugin), any(), any());

            SchedulerAdapter.runCommandReply(plugin, player, () -> {});
            verify(entityScheduler, org.mockito.Mockito.times(2)).run(eq(plugin), any(), any());

            CommandSender console = mock(CommandSender.class);
            SchedulerAdapter.runCommandReply(plugin, console, () -> {});
            verify(globalScheduler).run(eq(plugin), any());
        }
    }

    @Test
    void executeGlobalAndEntityRunInlineWhenPluginDisabled() {
        when(plugin.isEnabled()).thenReturn(false);
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        Player player = mock(Player.class);
        EntityScheduler entityScheduler = mock(EntityScheduler.class);
        lenient().when(player.getScheduler()).thenReturn(entityScheduler);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);
            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(false);
            bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(player)).thenReturn(false);

            AtomicBoolean globalRan = new AtomicBoolean(false);
            SchedulerAdapter.executeGlobal(plugin, () -> globalRan.set(true));
            assertTrue(globalRan.get());
            verify(globalScheduler, never()).run(any(), any());

            AtomicBoolean entityRan = new AtomicBoolean(false);
            SchedulerAdapter.executeEntity(plugin, player, () -> entityRan.set(true));
            assertTrue(entityRan.get());
            verify(entityScheduler, never()).run(any(), any(), any());
        }
    }

    @Test
    void illegalPluginAccessDuringShutdownReturnsCancelledNoopTask() {
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        when(globalScheduler.run(eq(plugin), any()))
            .thenThrow(new IllegalPluginAccessException("Plugin attempted to register task while disabled"));

        Player player = mock(Player.class);
        EntityScheduler entityScheduler = mock(EntityScheduler.class);
        when(player.getScheduler()).thenReturn(entityScheduler);
        when(entityScheduler.run(eq(plugin), any(), any()))
            .thenThrow(new IllegalPluginAccessException("Plugin attempted to register task while disabled"));

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);

            SchedulerAdapter.ScheduledTask task = SchedulerAdapter.runGlobalTask(plugin, () -> {});
            assertTrue(task.isCancelled());
            task.cancel();

            SchedulerAdapter.runEntityTask(plugin, player, () -> {});
            verify(entityScheduler).run(eq(plugin), any(), any());
        }
    }
}

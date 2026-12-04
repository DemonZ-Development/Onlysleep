package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.manager.SleepManager;
import com.demonzdevelopment.onlysleep.util.UpdateChecker;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OnlysleepCommandTest {

    private Onlysleep plugin;
    private ConfigManager config;
    private CommandSender sender;
    private OnlysleepCommand command;

    @BeforeEach
    void setUp() {
        plugin = mock(Onlysleep.class);
        config = mock(ConfigManager.class);
        sender = mock(CommandSender.class);
        command = new OnlysleepCommand(plugin, config);

        when(plugin.getLogger()).thenReturn(Logger.getLogger("OnlysleepCommandTest"));
        when(config.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
        when(config.getMessage(anyString(), anyMap())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void worldPermissionCanListWorlds() {
        FileConfiguration fileConfig = mock(FileConfiguration.class);
        when(sender.hasPermission("onlysleep.world")).thenReturn(true);
        when(config.getConfig()).thenReturn(fileConfig);
        when(fileConfig.getStringList("disabled-worlds")).thenReturn(List.of("world_nether"));

        command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"world", "list"});

        verify(sender).sendMessage("§eDisabled worlds: world_nether");
    }

    @Test
    void gamemodePermissionCanListGamemodes() {
        FileConfiguration fileConfig = mock(FileConfiguration.class);
        when(sender.hasPermission("onlysleep.gamemode")).thenReturn(true);
        when(config.getConfig()).thenReturn(fileConfig);
        when(fileConfig.getStringList("disabled-gamemodes")).thenReturn(List.of("CREATIVE"));

        command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"gamemode", "list"});

        verify(sender).sendMessage("§eDisabled gamemodes: CREATIVE");
    }

    @Test
    void invalidMorningTimeIsRejectedWithMessageKey() {
        when(sender.hasPermission("onlysleep.config")).thenReturn(true);

        command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"set", "morningtime", "24000"});

        verify(config, never()).setMorningTime(24000);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> phCaptor = ArgumentCaptor.forClass(Map.class);
        verify(config).getMessage(eq("command.set-fail"), phCaptor.capture());
        assertEquals("morningtime", phCaptor.getValue().get("key"));
        assertTrue(phCaptor.getValue().get("error").contains("0 and 23999"));
        verify(sender).sendMessage("command.set-fail");
    }

    @Test
    void helpUsesMessageKeysWithInvokedCommandAlias() {
        command.onCommand(sender, mock(Command.class), "os", new String[]{"help"});

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> phCaptor = ArgumentCaptor.forClass(Map.class);
        verify(config).getMessage(eq("help.set"), phCaptor.capture());
        assertEquals("os", phCaptor.getValue().get("cmd"));

        ArgumentCaptor<String> messages = ArgumentCaptor.forClass(String.class);
        verify(sender, atLeastOnce()).sendMessage(messages.capture());
        assertTrue(messages.getAllValues().contains("help.set"));
        assertTrue(messages.getAllValues().contains("help.dump"));
        assertTrue(messages.getAllValues().stream().noneMatch(m -> m.contains("%cmd%")));
    }

    @Test
    void toggleAndGetWorkForAfkAliases() {
        when(sender.hasPermission("onlysleep.config")).thenReturn(true);
        when(config.isCountAfkAsSleeping()).thenReturn(false);
        when(config.isExcludeAfkFromTotal()).thenReturn(true);
        when(config.getAfkTimeSeconds()).thenReturn(300);

        command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"toggle", "countafk"});
        verify(config).setValue("count-afk-as-sleeping", true);

        command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"toggle", "excludeafk"});
        verify(config).setValue("exclude-afk-from-total", false);

        command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"get", "afktime"});
        verify(config).getMessage(eq("command.get-success"), eq(Map.of("key", "afktime", "value", "300")));
    }

    @Test
    void disablingLoadedWorldCancelsActiveSleepState() {
        FileConfiguration fileConfig = mock(FileConfiguration.class);
        SleepManager sleepManager = mock(SleepManager.class);
        World world = mock(World.class);

        when(sender.hasPermission("onlysleep.world")).thenReturn(true);
        when(config.getConfig()).thenReturn(fileConfig);
        when(fileConfig.getStringList("disabled-worlds")).thenReturn(List.of());
        when(plugin.getSleepManager()).thenReturn(sleepManager);
        when(world.getName()).thenReturn("world_nether");

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getWorld("WORLD_NETHER")).thenReturn(world);

            command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"world", "disable", "WORLD_NETHER"});

            verify(config).setValue("disabled-worlds", List.of("world_nether"));
            verify(sleepManager).cleanupWorld(world);
            verify(sleepManager).applyGamerules();
            verify(sender).sendMessage("command.world-disabled");
        }
    }

    @Test
    void updateCommandReportsFailuresAndLinksCorrectly() {
        UpdateChecker checker = mock(UpdateChecker.class);
        Server server = mock(Server.class);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(sender.hasPermission("onlysleep.update")).thenReturn(true);
        when(plugin.getUpdateChecker()).thenReturn(checker);
        when(plugin.version()).thenReturn("1.5.0");
        when(plugin.getServer()).thenReturn(server);
        when(scheduler.runTask(any(), any(Runnable.class))).thenAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return mock(BukkitTask.class);
        });

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);

            when(checker.checkAsync()).thenReturn(CompletableFuture.completedFuture(
                new UpdateChecker.UpdateResult(false, null, "Check failed: timeout", true)));
            command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"update"});
            verify(sender).sendMessage("update.check-fail");

            when(checker.checkAsync()).thenReturn(CompletableFuture.completedFuture(
                new UpdateChecker.UpdateResult(true, "1.5.1", "Update available: 1.5.1", false)));
            command.onCommand(sender, mock(Command.class), "onlysleep", new String[]{"update"});
            verify(sender).sendMessage("update.available");
            verify(sender).sendMessage("update.available-links");
        }
    }

    @Test
    void skipCommandForcesSkipForPermittedPlayerAndRejectsDisabledWorld() {
        SleepManager sleepManager = mock(SleepManager.class);
        Player player = mock(Player.class);
        World world = mock(World.class);
        when(plugin.getSleepManager()).thenReturn(sleepManager);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        command.onCommand(player, mock(Command.class), "onlysleep", new String[]{"skip"});
        verify(player).sendMessage("command.no-permission");
        verify(sleepManager, never()).forceSkipNight(any());

        when(player.hasPermission("onlysleep.skip")).thenReturn(true);
        when(config.isWorldEnabled("world")).thenReturn(false);
        command.onCommand(player, mock(Command.class), "onlysleep", new String[]{"skip"});
        verify(player).sendMessage("sleep.world-disabled");
        verify(sleepManager, never()).forceSkipNight(any());

        when(config.isWorldEnabled("world")).thenReturn(true);
        command.onCommand(player, mock(Command.class), "onlysleep", new String[]{"skip"});
        verify(sleepManager).forceSkipNight(world);
        verify(config).getMessage("command.skip-success", Map.of("world", "world"));
        verify(player).sendMessage("command.skip-success");
    }

    @Test
    void statusAndNewConfigKeysReportLiveWorldAndCooldownOptions() {
        SleepManager sleepManager = mock(SleepManager.class);
        Player player = mock(Player.class);
        World world = mock(World.class);
        when(player.hasPermission("onlysleep.status")).thenReturn(true);
        when(player.hasPermission("onlysleep.config")).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");
        when(world.getTime()).thenReturn(14000L);
        when(plugin.getPlatform()).thenReturn(com.demonzdevelopment.onlysleep.util.PlatformAdapter.ServerPlatform.PAPER);
        when(plugin.version()).thenReturn("1.5.0");
        when(plugin.getSleepManager()).thenReturn(sleepManager);
        when(config.isWorldEnabled("world")).thenReturn(true);
        when(config.getSkipType()).thenReturn("instant");
        when(config.getSkipCooldownSeconds()).thenReturn(45);
        when(config.isActionBarSleeperOnly()).thenReturn(true);
        when(sleepManager.getSleepingCount(world)).thenReturn(1);
        when(sleepManager.getRequiredSleepingCount(world)).thenReturn(2);
        when(sleepManager.getTotalPlayerCount(world)).thenReturn(4);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getBukkitVersion).thenReturn("26.3-R0.1-SNAPSHOT");

            command.onCommand(player, mock(Command.class), "onlysleep", new String[]{"status"});

            ArgumentCaptor<String> messages = ArgumentCaptor.forClass(String.class);
            verify(player, atLeastOnce()).sendMessage(messages.capture());
            assertTrue(messages.getAllValues().stream().anyMatch(m -> m.contains("world") && m.contains("1") && m.contains("2") && m.contains("Night")));
        }

        command.onCommand(player, mock(Command.class), "onlysleep", new String[]{"set", "cooldown", "30"});
        verify(config).setSkipCooldownSeconds(30);

        command.onCommand(player, mock(Command.class), "onlysleep", new String[]{"toggle", "sleeperonly"});
        verify(config).setValue("ui.action-bar.sleeper-only", false);
    }
}

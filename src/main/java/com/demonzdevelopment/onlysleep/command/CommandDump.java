package com.demonzdevelopment.onlysleep.command;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;

final class CommandDump {

    private final Onlysleep plugin;
    private final ConfigManager configManager;

    CommandDump(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    void handleDump(CommandSender sender, String[] args) {
        if (!sender.hasPermission("onlysleep.dump") && !sender.hasPermission("onlysleep.admin") && !ConfigKeys.hasConfigPermission(sender)) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return;
        }
        sender.sendMessage(LegacyText.colorize("&eGenerating dump..."));

        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            String fileName = "dump-" + timestamp + ".txt";
            File dumpDir = new File(plugin.getDataFolder(), "dumps");
            if (!dumpDir.exists()) dumpDir.mkdirs();
            File dumpFile = new File(dumpDir, fileName);

            StringBuilder sb = new StringBuilder();
            sb.append("=== Onlysleep Dump ===\n");
            sb.append("Timestamp: ").append(timestamp).append("\n");
            sb.append("Plugin: Onlysleep v").append(plugin.version()).append("\n");
            sb.append("Platform: ").append(plugin.getPlatform().getDisplayName()).append(" | MC: ").append(PlatformAdapter.getMinecraftVersion()).append("\n");
            sb.append("Server: ").append(Bukkit.getVersion()).append(" | Bukkit: ").append(Bukkit.getBukkitVersion()).append("\n");
            sb.append("Java: ").append(System.getProperty("java.version")).append(" (").append(System.getProperty("java.vendor")).append(")\n");
            sb.append("OS: ").append(System.getProperty("os.name")).append(" ").append(System.getProperty("os.version")).append("\n");
            sb.append("\n--- Config (config.yml) ---\n");

            FileConfiguration cfg = configManager.getConfig();
            for (String key : cfg.getKeys(true)) {
                if (cfg.isConfigurationSection(key)) continue;
                Object val = cfg.get(key);
                sb.append(key).append(": ").append(val == null ? "null" : val.toString()).append("\n");
            }

            sb.append("\n--- Parsed Config ---\n");
            sb.append("sleep-percentage: ").append(configManager.getSleepPercentage()).append("\n");
            sb.append("skip-type: ").append(configManager.getSkipType()).append("\n");
            sb.append("per-world-sleep: ").append(configManager.isPerWorldSleep()).append("\n");
            sb.append("skip-delay-ticks: ").append(configManager.getSkipDelayTicks()).append("\n");
            sb.append("morning-time: ").append(configManager.getMorningTime()).append("\n");
            sb.append("reset-time: ").append(configManager.isResetTime()).append("\n");
            sb.append("gradual-skip-speed-ticks: ").append(configManager.getGradualSkipSpeedTicks()).append("\n");
            sb.append("clear-weather: ").append(configManager.isClearWeather()).append(" reset-weather: ").append(configManager.isResetWeather()).append("\n");
            sb.append("clear-thunder: ").append(configManager.isClearThunder()).append(" reset-thunder: ").append(configManager.isResetThunder()).append(" reset-weather-cycle: ").append(configManager.isResetWeatherCycle()).append("\n");
            sb.append("count-afk-as-sleeping: ").append(configManager.isCountAfkAsSleeping()).append(" exclude-afk-from-total: ").append(configManager.isExcludeAfkFromTotal()).append("\n");
            sb.append("count-spectators: ").append(configManager.isCountSpectators()).append(" count-flying: ").append(configManager.isCountFlying()).append(" ignore-creative: ").append(configManager.isIgnoreCreativeMode()).append("\n");
            sb.append("manage-gamerule: ").append(configManager.isManageGamerule()).append(" check-for-updates: ").append(configManager.isCheckForUpdates()).append("\n");
            sb.append("disabled-worlds: ").append(configManager.getConfig().getStringList("disabled-worlds")).append("\n");
            sb.append("disabled-gamemodes: ").append(configManager.getConfig().getStringList("disabled-gamemodes")).append("\n");

            sb.append("\n--- Worlds ---\n");
            for (org.bukkit.World world : Bukkit.getWorlds()) {
                sb.append("World: ").append(world.getName()).append(" (").append(world.getEnvironment()).append(") enabled=").append(configManager.isWorldEnabled(world.getName())).append("\n");
                sb.append("  Time: ").append(world.getTime()).append(" isNight=").append(com.demonzdevelopment.onlysleep.manager.SleepManager.isNight(world.getTime())).append(" storm=").append(world.hasStorm()).append(" thunder=").append(world.isThundering()).append("\n");
                try {
                    @SuppressWarnings("removal")
                    Integer gamerule = world.getGameRuleValue(org.bukkit.GameRule.PLAYERS_SLEEPING_PERCENTAGE);
                    sb.append("  Gamerule PLAYERS_SLEEPING_PERCENTAGE: ").append(gamerule).append("\n");
                } catch (Exception e) { sb.append("  Gamerule: error ").append(e.getMessage()).append("\n"); }
                sb.append("  Players in world: ").append(world.getPlayers().size()).append(" / global: ").append(Bukkit.getOnlinePlayers().size()).append("\n");
                try {
                    int total = plugin.getSleepManager().getTotalPlayerCount(world);
                    int sleeping = plugin.getSleepManager().getSleepingCount(world);
                    int required = plugin.getSleepManager().getRequiredSleepingCount(world);
                    boolean scheduled = plugin.getSleepManager().isSkipScheduled(world);
                    sb.append("  Eligible: ").append(total).append(" Sleeping: ").append(sleeping).append(" Required: ").append(required).append(" Scheduled: ").append(scheduled).append("\n");
                } catch (Exception e) { sb.append("  Sleep counts error: ").append(e.getMessage()).append("\n"); }
            }

            sb.append("\n--- Online Players ---\n");
            for (Player p : Bukkit.getOnlinePlayers()) {
                sb.append("Player: ").append(p.getName()).append(" UUID=").append(p.getUniqueId()).append(" World=").append(p.getWorld().getName()).append(" GM=").append(p.getGameMode());
                sb.append(" Flying=").append(p.isFlying()).append(" AllowFlight=").append(p.getAllowFlight()).append(" Op=").append(p.isOp());
                sb.append(" Exempt=").append(p.hasPermission("onlysleep.exempt"));
                try { sb.append(" Afk=").append(AfkTracker.isAfk(p)); } catch (Exception e) { sb.append(" Afk=err"); }
                try { sb.append(" Sleeping=").append(plugin.getSleepManager().isPlayerSleeping(p)); } catch (Exception e) { sb.append(" Sleeping=err"); }
                sb.append("\n");
            }

            sb.append("\n--- Messages (messages.yml excerpt) ---\n");
            FileConfiguration msgs = configManager.getMessages();
            for (String key : msgs.getKeys(true)) {
                if (msgs.isConfigurationSection(key)) continue;
                if (key.startsWith("command") || key.startsWith("help") || key.startsWith("update")) continue;
                sb.append(key).append(": ").append(msgs.getString(key)).append("\n");
            }

            sb.append("\n--- End Dump ---\n");
            Files.writeString(dumpFile.toPath(), sb.toString(), StandardCharsets.UTF_8);
            sender.sendMessage(LegacyText.colorize("&aDump saved to " + dumpFile.getPath()));
            plugin.getLogger().info("Dump created: " + dumpFile.getAbsolutePath());


            if (sender instanceof Player) {
                if (args.length > 1 && (args[1].equalsIgnoreCase("paste") || args[1].equalsIgnoreCase("upload"))) {
                    sender.sendMessage(LegacyText.colorize("&eUploading to paste..."));
                    startPasteUpload(sender, sb.toString());
                } else {
                    sender.sendMessage(LegacyText.colorize("&7Run /onlysleep dump paste to also upload to paste.mcsrv.top"));
                }
            } else {

                sender.sendMessage(LegacyText.colorize("&7--- Dump preview (first 20 lines) ---"));
                String[] lines = sb.toString().split("\n");
                for (int i = 0; i < Math.min(20, lines.length); i++) sender.sendMessage(LegacyText.colorize("&7") + lines[i]);
            }

        } catch (Exception e) {
            sender.sendMessage(LegacyText.colorize("&cDump failed: " + e.getMessage()));
            plugin.getLogger().log(Level.SEVERE, "Dump failed", e);
        }
    }

    private void startPasteUpload(CommandSender sender, String content) {
        Thread uploader = new Thread(() -> {
            try {
                String pasteUrl = uploadToPaste(content);
                SchedulerAdapter.runGlobalTask(plugin, () -> sender.sendMessage(LegacyText.colorize("&aPaste uploaded: &b" + pasteUrl)));
            } catch (Exception ex) {
                SchedulerAdapter.runGlobalTask(plugin, () -> sender.sendMessage(LegacyText.colorize("&cPaste upload failed: " + ex.getMessage())));
            }
        }, "Onlysleep-Paste-Upload");
        uploader.setDaemon(true);
        uploader.start();
    }

    private String uploadToPaste(String content) throws Exception {
        URL url = URI.create("https://paste.mcsrv.top/documents").toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        try (java.io.OutputStream os = conn.getOutputStream()) {
            os.write(content.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        if (code != 200) throw new java.io.IOException("HTTP " + code);
        String resp;
        try (java.io.InputStream is = conn.getInputStream()) { resp = new String(is.readAllBytes(), StandardCharsets.UTF_8); }

        String key = extractJsonStringValue(resp, "\"key\"");
        if (key == null) throw new java.io.IOException("Unexpected paste response: " + resp);
        return "https://paste.mcsrv.top/" + key;
    }

    private static String extractJsonStringValue(String json, String field) {
        int cursor = json.indexOf(field);
        if (cursor < 0) return null;
        cursor += field.length();
        while (cursor < json.length() && Character.isWhitespace(json.charAt(cursor))) cursor++;
        if (cursor >= json.length() || json.charAt(cursor) != ':') return null;
        cursor++;
        while (cursor < json.length() && Character.isWhitespace(json.charAt(cursor))) cursor++;
        if (cursor >= json.length() || json.charAt(cursor) != '"') return null;
        cursor++;
        int end = json.indexOf('"', cursor);
        if (end < 0) return null;
        return json.substring(cursor, end);
    }
}

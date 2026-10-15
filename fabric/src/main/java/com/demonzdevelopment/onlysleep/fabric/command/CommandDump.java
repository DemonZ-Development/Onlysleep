package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

final class CommandDump {

    private final OnlysleepMod mod;

    CommandDump(OnlysleepMod mod) {
        this.mod = mod;
    }

    void handleDump(CommandSourceStack src, boolean paste) {
        if (!mod.permissions().canDump(src)) { CommandFeedback.send(src, mod.config().getMessage("command.no-permission")); return; }
        CommandFeedback.send(src, LegacyText.of("&eGenerating dump..."));
        try {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            File dir = new File(mod.configDir().toFile(), "dumps");
            dir.mkdirs();
            File file = new File(dir, "dump-" + ts + ".txt");
            StringBuilder sb = new StringBuilder();
            sb.append("=== Onlysleep Fabric Dump ===\nTS: ").append(ts).append("\nVer: ").append(mod.version()).append(" MC: ").append(mod.minecraftVersion()).append("\n");
            sb.append("Config:\n");
            for (String k : mod.config().getStringList("disabled-worlds")) sb.append("  disabled-worlds: ").append(k).append("\n");

            sb.append("sleep-percentage: ").append(mod.config().getSleepPercentage()).append("\n");
            sb.append("skip-type: ").append(mod.config().getSkipType()).append("\n");
            sb.append("per-world-sleep: ").append(mod.config().isPerWorldSleep()).append("\n");
            if (mod.server() != null) {
                sb.append("\nWorlds:\n");
                for (ServerLevel lvl : mod.server().getAllLevels()) {
                    String wk = SleepManager.worldKey(lvl);
                    sb.append(" ").append(wk).append(" enabled=").append(mod.config().isWorldEnabled(wk));
                    sb.append(" time=").append(mod.sleepManager().dayTimeOf(lvl)).append(" players=").append(lvl.players().size());
                    try { sb.append(" eligible=").append(mod.sleepManager().getTotalPlayerCount(lvl)).append(" sleeping=").append(mod.sleepManager().getSleepingCount(lvl)).append(" required=").append(mod.sleepManager().getRequiredSleepingCount(lvl)); } catch (Exception e) {}
                    sb.append("\n");
                }
                sb.append("\nPlayers:\n");
                for (ServerPlayer p : mod.server().getPlayerList().getPlayers()) {
                    sb.append(" ").append(p.getName().getString()).append(" world=").append(p.level().dimension().identifier()).append(" gm=").append(p.gameMode.getGameModeForPlayer());
                    sb.append(" flying=").append(p.getAbilities().flying).append(" exempt=").append(mod.permissions().isExempt(p));
                    try { sb.append(" afk=").append(AfkTracker.isAfk(p)); } catch (Exception e) {}
                    sb.append("\n");
                }
            }
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
            CommandFeedback.send(src, LegacyText.of("&aDump saved to &b" + file.getPath()));
            mod.logger().info("Dump created: {}", file.getAbsolutePath());
            if (paste) {
                CommandFeedback.send(src, LegacyText.of("&eUploading..."));
                new Thread(() -> {
                    try {
                        String url = uploadToPaste(sb.toString());
                        mod.scheduler().runSync(() -> CommandFeedback.send(src, LegacyText.of("&aPaste: &b" + url)));
                    } catch (Exception ex) { mod.scheduler().runSync(() -> CommandFeedback.send(src, LegacyText.of("&cPaste failed: " + ex.getMessage()))); }
                }).start();
            }
        } catch (Exception e) { CommandFeedback.send(src, LegacyText.of("&cDump failed: " + e.getMessage())); }
    }

    private String uploadToPaste(String c) throws Exception {
        URL url = URI.create("https://paste.mcsrv.top/documents").toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST"); conn.setDoOutput(true); conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
        conn.setConnectTimeout(5000); conn.setReadTimeout(5000);
        try (OutputStream os = conn.getOutputStream()) { os.write(c.getBytes(StandardCharsets.UTF_8)); }
        if (conn.getResponseCode() != 200) throw new IOException("HTTP " + conn.getResponseCode());
        String resp = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String key = extractJsonStringValue(resp, "\"key\"");
        if (key == null) throw new IOException("Unexpected paste response: " + resp);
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

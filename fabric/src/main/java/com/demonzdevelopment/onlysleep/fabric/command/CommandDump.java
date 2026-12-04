package com.demonzdevelopment.onlysleep.fabric.command;

import com.demonzdevelopment.onlysleep.common.PasteUploader;
import com.demonzdevelopment.onlysleep.fabric.OnlysleepMod;
import com.demonzdevelopment.onlysleep.fabric.SleepManager;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

final class CommandDump {

    private final OnlysleepMod mod;

    CommandDump(OnlysleepMod mod) {
        this.mod = mod;
    }

    void handleDump(CommandSourceStack src, boolean paste) {
        if (!mod.permissions().canDump(src)) {
            CommandFeedback.send(src, mod.config().getMessage("command.no-permission"));
            return;
        }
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
                    try {
                        sb.append(" eligible=").append(mod.sleepManager().getTotalPlayerCount(lvl))
                            .append(" sleeping=").append(mod.sleepManager().getSleepingCount(lvl))
                            .append(" required=").append(mod.sleepManager().getRequiredSleepingCount(lvl));
                    } catch (Exception e) {}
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
            String content = sb.toString();
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
            String sizeKb = String.format(Locale.ROOT, "%.1f", Math.max(0.1, content.getBytes(StandardCharsets.UTF_8).length / 1024.0));
            CommandFeedback.send(src, mod.config().getMessage("command.dump-success", Map.of(
                "file", file.getPath(), "size", sizeKb)));
            mod.logger().info("Dump created: {}", file.getAbsolutePath());
            if (paste) {
                CommandFeedback.send(src, mod.config().getMessage("command.dump-uploading"));
                Thread uploader = new Thread(() -> {
                    try {
                        String url = PasteUploader.upload(content);
                        mod.scheduler().runSync(() -> CommandFeedback.send(src,
                            mod.config().getMessage("command.dump-uploaded", Map.of("url", url))));
                    } catch (Exception ex) {
                        String err = ex.getMessage() == null ? "unknown error" : ex.getMessage();
                        mod.scheduler().runSync(() -> CommandFeedback.send(src,
                            mod.config().getMessage("command.dump-fail", Map.of("error", err))));
                    }
                }, "Onlysleep-Fabric-Paste-Upload");
                uploader.setDaemon(true);
                uploader.start();
            }
        } catch (Exception e) {
            String err = e.getMessage() == null ? "unknown error" : e.getMessage();
            CommandFeedback.send(src, mod.config().getMessage("command.dump-fail", Map.of("error", err)));
        }
    }
}

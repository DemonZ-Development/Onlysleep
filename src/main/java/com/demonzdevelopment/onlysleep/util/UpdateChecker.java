package com.demonzdevelopment.onlysleep.util;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.common.ModrinthUpdater;

import java.util.concurrent.CompletableFuture;

public final class UpdateChecker {

    private static final String LOADERS = "%5B%22paper%22%2C%22spigot%22%2C%22folia%22%5D";

    private final Onlysleep plugin;
    private volatile CompletableFuture<UpdateResult> inFlight;

    public UpdateChecker(Onlysleep plugin) {
        this.plugin = plugin;
    }

    public CompletableFuture<UpdateResult> checkAsync() {
        synchronized (this) {
            if (inFlight != null && !inFlight.isDone()) {
                return inFlight;
            }
            inFlight = CompletableFuture.supplyAsync(() -> {
                String current = plugin.version();
                String platform = PlatformAdapter.getPlatform().name().toLowerCase(java.util.Locale.ROOT);
                ModrinthUpdater.CheckResult res = ModrinthUpdater.check(
                    current, LOADERS, platform, PlatformAdapter.getMinecraftVersion(), "Onlysleep/" + current);
                return new UpdateResult(
                    res.updateAvailable(), res.latestVersion(), res.message(), res.failed(), res.source());
            });
            return inFlight;
        }
    }

    public static class UpdateResult {
        private final boolean updateAvailable;
        private final String latestVersion;
        private final String message;
        private final boolean failed;
        private final String source;

        public UpdateResult(boolean updateAvailable, String latestVersion, String message) {
            this(updateAvailable, latestVersion, message, false, null);
        }

        public UpdateResult(boolean updateAvailable, String latestVersion, String message, boolean failed) {
            this(updateAvailable, latestVersion, message, failed, null);
        }

        public UpdateResult(boolean updateAvailable, String latestVersion, String message, boolean failed, String source) {
            this.updateAvailable = updateAvailable;
            this.latestVersion = latestVersion;
            this.message = message;
            this.failed = failed;
            this.source = source;
        }

        public boolean isUpdateAvailable() { return updateAvailable; }
        public String getLatestVersion() { return latestVersion; }
        public String getMessage() { return message; }
        public boolean isFailed() { return failed; }
        public String getSource() { return source; }
    }
}

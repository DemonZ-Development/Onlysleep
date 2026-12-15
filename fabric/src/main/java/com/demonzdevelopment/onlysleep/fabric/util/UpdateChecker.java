package com.demonzdevelopment.onlysleep.fabric.util;

import com.demonzdevelopment.onlysleep.common.ModrinthUpdater;

import java.util.concurrent.CompletableFuture;

public final class UpdateChecker {

    private static final String LOADERS = "%5B%22fabric%22%5D";

    private final String currentVersion;
    private final String mcVersion;
    private volatile CompletableFuture<Result> inFlight;

    public UpdateChecker(String currentVersion) {
        this(currentVersion, null);
    }

    public UpdateChecker(String currentVersion, String mcVersion) {
        this.currentVersion = currentVersion;
        this.mcVersion = mcVersion;
    }

    public CompletableFuture<Result> checkAsync() {
        synchronized (this) {
            if (inFlight != null && !inFlight.isDone()) {
                return inFlight;
            }
            inFlight = CompletableFuture.supplyAsync(() -> {
                ModrinthUpdater.CheckResult res = ModrinthUpdater.check(
                    currentVersion, LOADERS, "fabric", mcVersion, "Onlysleep-Fabric/" + currentVersion);
                return new Result(
                    res.updateAvailable(), res.latestVersion(), res.message(), res.failed(), res.source());
            });
            return inFlight;
        }
    }

    public record Result(boolean updateAvailable, String latestVersion, String message, boolean failed, String source) {
        public Result(boolean updateAvailable, String latestVersion, String message) {
            this(updateAvailable, latestVersion, message, false, null);
        }

        public Result(boolean updateAvailable, String latestVersion, String message, boolean failed) {
            this(updateAvailable, latestVersion, message, failed, null);
        }
    }
}

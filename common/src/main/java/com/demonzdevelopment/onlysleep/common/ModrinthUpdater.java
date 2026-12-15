package com.demonzdevelopment.onlysleep.common;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class ModrinthUpdater {

    private static final String MODRINTH_API = "https://api.modrinth.com/v2/project/onlysleep/version";
    private static final String DEMONZ_API = "https://demonz.org/api/projects/onlysleep/updates";
    private static final Duration TIMEOUT = Duration.ofSeconds(8);
    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(TIMEOUT)
        .build();

    public record CheckResult(boolean updateAvailable, String latestVersion, String message, boolean failed, String source) {
        public CheckResult(boolean updateAvailable, String latestVersion, String message, boolean failed) {
            this(updateAvailable, latestVersion, message, failed, null);
        }
    }

    private record SourceResponse(String latestVersion, String sourceName, String error) {
        boolean ok() {
            return latestVersion != null && !latestVersion.isBlank();
        }
    }

    private ModrinthUpdater() {}

    public static CheckResult check(String currentVersion, String loadersParam, String userAgent) {
        return check(currentVersion, loadersParam, "paper", userAgent);
    }

    public static CheckResult check(String currentVersion, String loadersParam, String platform, String userAgent) {
        return check(currentVersion, loadersParam, platform, null, userAgent);
    }

    public static CheckResult check(String currentVersion, String loadersParam, String platform, String mcVersion, String userAgent) {
        CompletableFuture<SourceResponse> modrinthFuture = CompletableFuture.supplyAsync(() ->
            fetchModrinth(loadersParam, mcVersion, userAgent));
        CompletableFuture<SourceResponse> demonzFuture = CompletableFuture.supplyAsync(() ->
            fetchDemonZ(currentVersion, platform, mcVersion, userAgent));

        SourceResponse modrinth = modrinthFuture.join();
        SourceResponse demonz = demonzFuture.join();

        return combine(currentVersion, modrinth, demonz);
    }

    static CheckResult combine(String currentVersion, SourceResponse modrinth, SourceResponse demonz) {
        if (!modrinth.ok() && !demonz.ok()) {
            String detail = demonz.error() != null ? demonz.error() : modrinth.error();
            return new CheckResult(false, null, detail != null ? detail : "Check failed", true, null);
        }

        String bestVersion;
        String source;
        if (modrinth.ok() && demonz.ok()) {
            int cmp = VersionComparator.compare(modrinth.latestVersion(), demonz.latestVersion());
            if (cmp > 0) {
                bestVersion = modrinth.latestVersion();
                source = "Modrinth";
            } else if (cmp < 0) {
                bestVersion = demonz.latestVersion();
                source = "DemonZ";
            } else {
                bestVersion = demonz.latestVersion();
                source = "DemonZ & Modrinth";
            }
        } else if (demonz.ok()) {
            bestVersion = demonz.latestVersion();
            source = "DemonZ";
        } else {
            bestVersion = modrinth.latestVersion();
            source = "Modrinth";
        }

        boolean updateAvailable = VersionComparator.compare(currentVersion, bestVersion) < 0;
        String message = updateAvailable
            ? "Update available: " + bestVersion + " (via " + source + ")"
            : "Up to date";
        return new CheckResult(updateAvailable, bestVersion, message, false, source);
    }

    static CheckResult combineVersions(String currentVersion, String modrinthVersion, String modrinthErr,
                                       String demonzVersion, String demonzErr) {
        return combine(
            currentVersion,
            new SourceResponse(modrinthVersion, "Modrinth", modrinthErr),
            new SourceResponse(demonzVersion, "DemonZ", demonzErr)
        );
    }

    static String buildModrinthUrl(String loadersParam, String mcVersion) {
        String url = MODRINTH_API + "?loaders=" + loadersParam;
        if (mcVersion != null && !mcVersion.isBlank()) {
            url += "&game_versions=%5B%22" + URLEncoder.encode(mcVersion.trim(), StandardCharsets.UTF_8).replace("+", "%20") + "%22%5D";
        }
        return url;
    }

    static String buildDemonZUrl(String currentVersion, String platform, String mcVersion) {
        String encodedVer = URLEncoder.encode(currentVersion == null ? "0.0.0" : currentVersion, StandardCharsets.UTF_8);
        String encodedPlatform = URLEncoder.encode(platform == null ? "paper" : platform, StandardCharsets.UTF_8);
        String url = DEMONZ_API + "?current_version=" + encodedVer + "&platform=" + encodedPlatform + "&channel=stable";
        if (mcVersion != null && !mcVersion.isBlank()) {
            url += "&mc=" + URLEncoder.encode(mcVersion.trim(), StandardCharsets.UTF_8);
        }
        return url;
    }

    private static SourceResponse fetchModrinth(String loadersParam, String mcVersion, String userAgent) {
        String body = httpGet(buildModrinthUrl(loadersParam, mcVersion), userAgent);
        if (body == null) {
            return new SourceResponse(null, "Modrinth", "Modrinth check failed");
        }
        if (body.trim().equals("[]")) {
            return new SourceResponse(null, "Modrinth", null);
        }
        String latest = extractLatestModrinthVersion(body);
        if (latest == null) {
            return new SourceResponse(null, "Modrinth", "Could not parse Modrinth version info");
        }
        return new SourceResponse(latest, "Modrinth", null);
    }

    private static SourceResponse fetchDemonZ(String currentVersion, String platform, String mcVersion, String userAgent) {
        String body = httpGet(buildDemonZUrl(currentVersion, platform, mcVersion), userAgent);
        if (body == null) {
            return new SourceResponse(null, "DemonZ", "DemonZ API check failed");
        }
        String latest = extractLatestDemonZVersion(body);
        if (latest == null) {
            return new SourceResponse(null, "DemonZ", "Could not parse DemonZ version info");
        }
        return new SourceResponse(latest, "DemonZ", null);
    }

    private static String httpGet(String urlString, String userAgent) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(urlString))
                .timeout(TIMEOUT)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                return null;
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    static String extractLatestVersion(String json) {
        return extractLatestModrinthVersion(json);
    }

    static String extractLatestModrinthVersion(String json) {
        if (json == null) return null;
        String field = "\"version_number\"";
        int idx = 0;
        String best = null;
        while (idx < json.length()) {
            int pos = json.indexOf(field, idx);
            if (pos < 0) break;
            String candidate = JsonStrings.extractValue(json, field, pos);
            if (candidate != null && (best == null || VersionComparator.compare(best, candidate) < 0)) {
                best = candidate;
            }
            idx = pos + field.length();
        }
        return best;
    }

    static String extractLatestDemonZVersion(String json) {
        return JsonStrings.extractValue(json, "\"latest_version\"");
    }
}

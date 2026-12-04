package com.demonzdevelopment.onlysleep.common;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class PasteUploader {

    private static final String ENDPOINT = "https://paste.mcsrv.top/documents";
    private static final String BASE_URL = "https://paste.mcsrv.top/";
    private static final Duration TIMEOUT = Duration.ofSeconds(8);
    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(TIMEOUT)
        .build();

    private PasteUploader() {}

    public static String upload(String content) throws IOException {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
                .timeout(TIMEOUT)
                .header("Content-Type", "text/plain; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(content, StandardCharsets.UTF_8))
                .build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode());
            }
            String resp = response.body();
            String key = JsonStrings.extractValue(resp, "\"key\"");
            if (key == null) {
                throw new IOException("Unexpected paste response: " + resp);
            }
            return BASE_URL + key;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Upload interrupted", e);
        }
    }
}

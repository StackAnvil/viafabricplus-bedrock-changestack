/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.servers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.Nullable;

/** Reads optional server metadata through HTTP NetherNet signaling. */
public final class BedrockServerStatus {

    private static final Duration TIMEOUT = Duration.ofMillis(1200);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    private BedrockServerStatus() {
    }

    public static CompletableFuture<@Nullable Status> ping(final BedrockServerCatalog.Server server) {
        if (!server.hasAddress()) {
            return CompletableFuture.completedFuture(null);
        }
        final URI uri;
        try {
            uri = new URI("http", null, server.host(), server.port(), "/v1/join", null, null);
        } catch (Exception exception) {
            return CompletableFuture.completedFuture(null);
        }
        final long start = System.nanoTime();
        final HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).GET().build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).handle((response, error) -> {
            if (error != null || response.statusCode() / 100 != 2 || response.body().isBlank()) {
                return null;
            }
            try {
                return parse(response.body(), (System.nanoTime() - start) / 1_000_000L);
            } catch (IOException exception) {
                return null;
            }
        });
    }

    static Status parse(final String body, final long latency) throws IOException {
        try {
            final JsonObject info = JsonParser.parseString(body).getAsJsonObject();
            final int players = info.get("players").getAsInt();
            final int maxPlayers = info.get("maxPlayers").getAsInt();
            if (players < 0 || maxPlayers < 0 || players > maxPlayers) {
                throw new IllegalArgumentException("Invalid player counts");
            }
            return new Status(players, maxPlayers, latency, info.get("name").getAsString(), info.get("version").getAsString());
        } catch (RuntimeException exception) {
            throw new IOException("Bedrock server sent invalid HTTP status metadata", exception);
        }
    }

    public record Status(int players, int maxPlayers, long latencyMillis, String motd, String version) {
    }

}

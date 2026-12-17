/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.servers;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.concurrent.CompletableFuture;
import net.raphimc.viabedrock.netty.nethernet.BedrockHttpSignaling;
import org.jetbrains.annotations.Nullable;

/** Reads optional server metadata through HTTP NetherNet signaling. */
public final class BedrockServerStatus {

    private BedrockServerStatus() {
    }

    public static CompletableFuture<@Nullable Status> ping(final BedrockServerCatalog.Server server) {
        if (!server.hasAddress()) {
            return CompletableFuture.completedFuture(null);
        }
        final InetSocketAddress address;
        try {
            // Validate the catalog value as a host before signaling builds a URL from it.
            final URI endpoint = new URI("https", null, server.host(), server.port(), null, null, null);
            if (endpoint.getPort() != server.port() || endpoint.getUserInfo() != null || !endpoint.getPath().isEmpty()) {
                return CompletableFuture.completedFuture(null);
            }
            final String host = endpoint.getHost();
            final String name = host.startsWith("[") ? host.substring(1, host.length() - 1) : host;
            address = InetSocketAddress.createUnresolved(name, server.port());
        } catch (URISyntaxException | IllegalArgumentException exception) {
            return CompletableFuture.completedFuture(null);
        }
        final long start = System.nanoTime();
        return BedrockHttpSignaling.requestJoinInfo(address).handle((response, error) -> {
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

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.protocoltranslator.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** The server status that an HTTP NetherNet server reports from its capability endpoint. */
public record NetherNetServerStatus(String name, String version, int protocol, int players, int maxPlayers) {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    /** Blocks for at most a few seconds. Throws when the server does not answer with a valid status. */
    public static NetherNetServerStatus query(final String host, final int port) throws IOException, InterruptedException {
        final URI uri;
        try {
            uri = new URI("http", null, host, port, "/v1/join", null, null);
        } catch (URISyntaxException exception) {
            throw new IOException("Invalid NetherNet server address", exception);
        }
        final HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).GET().build();
        final HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IOException("NetherNet status request failed with HTTP " + response.statusCode());
        }
        try {
            final JsonObject info = JsonParser.parseString(response.body()).getAsJsonObject();
            return new NetherNetServerStatus(info.get("name").getAsString(), info.get("version").getAsString(),
                info.get("protocol").getAsInt(), info.get("players").getAsInt(), info.get("maxPlayers").getAsInt());
        } catch (RuntimeException exception) {
            throw new IOException("Invalid NetherNet status response", exception);
        }
    }

}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.protocoltranslator.network;

import java.net.InetSocketAddress;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.raphimc.viabedrock.netty.nethernet.BedrockHttpSignaling;

/** Checks for the HTTP NetherNet capability endpoint that native clients query before they join a server. */
public final class NetherNetHttpProbe {

    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private NetherNetHttpProbe() {
    }

    /**
     * Blocks until the server accepts or rejects the capability request, for at most a few seconds.
     * The request tries HTTPS before plaintext like a join, because public servers answer only over TLS.
     */
    public static boolean accepts(final String host, final int port) {
        final CompletableFuture<HttpResponse<String>> request =
            BedrockHttpSignaling.requestJoinInfo(InetSocketAddress.createUnresolved(host, port));
        try {
            return request.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS).statusCode() / 100 == 2;
        } catch (final ExecutionException | TimeoutException ignored) {
            request.cancel(true);
            return false;
        } catch (final InterruptedException ignored) {
            request.cancel(true);
            Thread.currentThread().interrupt();
            return false;
        }
    }

}

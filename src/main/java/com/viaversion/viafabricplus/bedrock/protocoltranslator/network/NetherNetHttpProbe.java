/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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

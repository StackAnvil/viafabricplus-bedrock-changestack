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

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetherNetHttpProbeTest {
    @Test
    void acceptsAServerThatAnswersTheNativeCapabilityRequest() throws IOException {
        final HttpServer server = capabilityServer(200);
        try {
            assertTrue(NetherNetHttpProbe.accepts("127.0.0.1", server.getAddress().getPort()));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsAnHttpServerWithoutTheCapabilityEndpoint() throws IOException {
        final HttpServer server = capabilityServer(404);
        try {
            assertFalse(NetherNetHttpProbe.accepts("127.0.0.1", server.getAddress().getPort()));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsAJavaServerThatClosesTheConnectionOnAnHttpRequest() throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            final Thread java = Thread.ofVirtual().start(() -> {
                try (Socket client = server.accept()) {
                    client.getInputStream().read();
                } catch (IOException ignored) {
                }
            });
            assertFalse(NetherNetHttpProbe.accepts("127.0.0.1", server.getLocalPort()));
            java.join();
        }
    }

    private static HttpServer capabilityServer(final int status) throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(exchange.getRequestURI().getPath().equals("/v1/join") ? status : 404, -1);
            exchange.close();
        });
        server.start();
        return server;
    }
}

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

package com.viaversion.viafabricplus.bedrock.servers;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockServerStatusTest {

    @Test
    void invalidPlayerCountsCannotWrapOrTruncateIntoRange() {
        for (final String players : List.of("1.5", "4294967297")) {
            final String body = """
                {"players":%s,"maxPlayers":8,"name":"Test","version":"1.26.70"}
                """.formatted(players);
            assertThrows(IOException.class, () -> BedrockServerStatus.parse(body, 5), players);
        }
    }

    @Test
    void triesTlsBeforeReadingMetadataFromAPlaintextOnlyServer() throws Exception {
        final String body = "{\"players\":2,\"maxPlayers\":8,\"name\":\"Local world\",\"version\":\"1.26.70\"}";
        final var status = pingPlaintextServer(body);
        assertNotNull(status);
        assertEquals(2, status.players());
        assertEquals(8, status.maxPlayers());
        assertEquals("Local world", status.motd());
        assertEquals("1.26.70", status.version());
    }

    @Test
    void treatsEmptyAndInvalidServerMetadataAsUnavailable() throws Exception {
        assertNull(pingPlaintextServer(""));
        assertNull(pingPlaintextServer("{\"players\":9,\"maxPlayers\":8,\"name\":\"Test\",\"version\":\"1.26.70\"}"));
    }

    private static BedrockServerStatus.Status pingPlaintextServer(final String body) throws Exception {
        try (final var listener = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))) {
            listener.setSoTimeout(5000);
            final var server = new BedrockServerCatalog.Server("local", "local", "Local", "", "", "127.0.0.1",
                listener.getLocalPort(), "", "", "", "", List.of(), null);
            final var ping = BedrockServerStatus.ping(server);
            try (final var tls = listener.accept()) {
                tls.setSoTimeout(5000);
                final var input = new DataInputStream(tls.getInputStream());
                assertEquals(22, input.readUnsignedByte(), "TLS handshake");
                input.skipNBytes(2);
                input.skipNBytes(input.readUnsignedShort());
                // Fatal handshake_failure, as returned by plaintext-only BDS.
                tls.getOutputStream().write(new byte[]{21, 3, 3, 0, 2, 2, 40});
            }
            try (final var http = listener.accept()) {
                http.setSoTimeout(5000);
                final var input = new BufferedReader(new InputStreamReader(http.getInputStream(), StandardCharsets.US_ASCII));
                assertEquals("GET /v1/join HTTP/1.1", input.readLine());
                while (!input.readLine().isEmpty()) {
                    // Consume the request headers.
                }
                http.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Length: " + body.length() + "\r\n\r\n" + body)
                    .getBytes(StandardCharsets.US_ASCII));
            }
            return ping.get(5, TimeUnit.SECONDS);
        }
    }
}

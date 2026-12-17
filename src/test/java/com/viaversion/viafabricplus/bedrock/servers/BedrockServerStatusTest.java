package com.viaversion.viafabricplus.bedrock.servers;

import java.io.BufferedReader;
import java.io.DataInputStream;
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
                listener.getLocalPort(), "", "", "", "", List.of());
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

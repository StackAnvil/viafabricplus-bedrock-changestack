package com.viaversion.viafabricplus.bedrock.servers;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockServerStatusTest {

    @Test
    void readsHttpMetadataAndAllowsSuccessfulCapabilitiesWithoutMetadata() throws Exception {
        final HttpServer http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final String[] body = {"{\"players\":2,\"maxPlayers\":8,\"name\":\"Local world\",\"version\":\"1.26.60\"}"};
        http.createContext("/v1/join", exchange -> {
            assertEquals("GET", exchange.getRequestMethod());
            final byte[] bytes = body[0].getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length == 0 ? -1 : bytes.length);
            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });
        http.start();
        try {
            final var server = new BedrockServerCatalog.Server("local", "local", "Local", "", "", "127.0.0.1",
                http.getAddress().getPort(), false, 0, "", "", "", "", List.of());
            final var status = BedrockServerStatus.ping(server).get(5, TimeUnit.SECONDS);
            assertNotNull(status);
            assertEquals(2, status.players());
            assertEquals(8, status.maxPlayers());
            assertEquals("Local world", status.motd());
            assertEquals("1.26.60", status.version());
            body[0] = "";
            assertNull(BedrockServerStatus.ping(server).get(5, TimeUnit.SECONDS));
            body[0] = "{\"players\":9,\"maxPlayers\":8}";
            assertNull(BedrockServerStatus.ping(server).get(5, TimeUnit.SECONDS));
        } finally {
            http.stop(0);
        }
    }

}

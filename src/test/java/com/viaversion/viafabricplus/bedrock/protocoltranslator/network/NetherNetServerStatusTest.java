package com.viaversion.viafabricplus.bedrock.protocoltranslator.network;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NetherNetServerStatusTest {
    @Test
    void readsTheStatusThatTheCapabilityEndpointReports() throws Exception {
        final HttpServer server = statusServer(200, """
                {"name":"Nythera Playground","version":"1.26.65","protocol":975,"players":3,"maxPlayers":20}""");
        try {
            assertEquals(new NetherNetServerStatus("Nythera Playground", "1.26.65", 975, 3, 20),
                NetherNetServerStatus.query("127.0.0.1", server.getAddress().getPort()));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void failsForAServerThatRejectsTheRequestOrAnswersWithoutAStatus() throws IOException {
        for (final HttpServer server : new HttpServer[]{statusServer(404, "{}"), statusServer(200, "<html></html>")}) {
            try {
                assertThrows(IOException.class, () -> NetherNetServerStatus.query("127.0.0.1", server.getAddress().getPort()));
            } finally {
                server.stop(0);
            }
        }
    }

    @Test
    void failsForAnAddressWithoutAServer() throws IOException {
        final int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            port = socket.getLocalPort();
        }
        assertThrows(IOException.class, () -> NetherNetServerStatus.query("127.0.0.1", port));
    }

    private static HttpServer statusServer(final int status, final String body) throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(exchange.getRequestURI().getPath().equals("/v1/join") ? status : 404, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }
}

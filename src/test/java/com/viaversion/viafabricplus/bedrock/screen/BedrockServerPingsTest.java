/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.servers.BedrockServerCatalog.Server;
import com.viaversion.viafabricplus.bedrock.servers.BedrockServerStatus.Status;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockServerPingsTest {

    @Test
    void serversPingedDuringAFailedCatalogRefreshArePingedAgain() {
        final List<CompletableFuture<Status>> started = new ArrayList<>();
        final var pings = new BedrockServerPings(_ -> {
            final var reply = new CompletableFuture<Status>();
            started.add(reply);
            return reply;
        }, Runnable::run);
        final var catalog = List.of(new Server("hive", "hive", "The Hive", "", "", "geo.hivebedrock.network", 19132,
            true, 0, "", "", "", "", List.of()));

        pings.ping(catalog);
        pings.ping(catalog);
        assertEquals(1, started.size(), "one ping in flight per server");

        // A refresh starts while the ping is in flight, then fails and keeps the old catalog.
        pings.restart();
        started.getFirst().complete(new Status(1, 10, 20, "stale", "1.26.60"));
        assertNull(pings.status("hive"));

        pings.ping(catalog);
        assertEquals(2, started.size());
        final var status = new Status(2, 10, 25, "current", "1.26.60");
        started.get(1).complete(status);
        assertEquals(status, pings.status("hive"));
    }
}

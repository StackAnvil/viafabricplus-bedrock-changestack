/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.servers.BedrockServerCatalog.Server;
import com.viaversion.viafabricplus.bedrock.servers.BedrockServerStatus.Status;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;

/** Keeps one status ping in flight per catalog server and ignores replies for a replaced catalog. */
final class BedrockServerPings {
    private final Function<Server, CompletableFuture<Status>> ping;
    private final Executor gameThread;
    private final Map<String, Status> statuses = new HashMap<>();
    private final Set<String> pending = new HashSet<>();
    private int catalog;

    BedrockServerPings(final Function<Server, CompletableFuture<Status>> ping, final Executor gameThread) {
        this.ping = ping;
        this.gameThread = gameThread;
    }

    /** Pings each server that has an address and no ping in flight. */
    void ping(final List<Server> servers) {
        final int current = this.catalog;
        for (final Server server : servers) {
            if (!server.hasAddress() || !this.pending.add(server.id())) continue;
            this.ping.apply(server).whenComplete((status, error) -> this.gameThread.execute(() -> {
                if (current != this.catalog) return;
                this.pending.remove(server.id());
                if (status != null) this.statuses.put(server.id(), status);
            }));
        }
    }

    /**
     * Releases the pings in flight when a catalog load starts. Their replies are ignored, so a failed load would
     * otherwise keep the old catalog's servers marked as pending and never ping them again.
     */
    void restart() {
        this.catalog++;
        this.pending.clear();
    }

    /** Forgets every status, for a newly loaded catalog or a signed-out account. */
    void clear() {
        this.restart();
        this.statuses.clear();
    }

    @Nullable Status status(final String id) {
        return this.statuses.get(id);
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.Connection;
import net.raphimc.viabedrock.api.model.NativeBlockIdentifiers;
import net.raphimc.viabedrock.api.model.NativeBlockView;

/** Client lifecycle adapter for the core's authoritative block mirror. */
public final class BedrockNativeBlocks {
    private static final NativeBlockView VIEW = new NativeBlockView();
    private static ClientLevel level;
    private static volatile long generation;

    private BedrockNativeBlocks() {}

    public static void accept(final Connection connection, final NativeBlockIdentifiers message) {
        final Minecraft minecraft = Minecraft.getInstance();
        final long receivedGeneration = generation;
        minecraft.execute(() -> {
            final var listener = minecraft.getConnection();
            if (receivedGeneration != generation || minecraft.level == null || !connection.isConnected()
                    || listener == null || listener.getConnection() != connection) return;
            synchronizeLevel(minecraft);
            VIEW.accept(message);
        });
    }

    public static void clear() {
        final Minecraft minecraft = Minecraft.getInstance();
        final long clearedGeneration = ++generation;
        minecraft.execute(() -> {
            if (generation != clearedGeneration) return;
            VIEW.clear();
            level = null;
        });
    }

    /** Exact native runtime identity and properties for either block layer on the client thread. */
    public static NativeBlockIdentifiers.Name state(final int x, final int y, final int z, final int layer) {
        synchronizeLevel(Minecraft.getInstance());
        return VIEW.state(x, y, z, layer);
    }

    static BedrockParticleBlocks.World world() {
        final Minecraft minecraft = Minecraft.getInstance();
        synchronizeLevel(minecraft);
        return VIEW.ready() ? VIEW::block : null;
    }

    private static void synchronizeLevel(final Minecraft minecraft) {
        if (level == minecraft.level) return;
        VIEW.clear();
        level = minecraft.level;
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;

import java.io.IOException;
import java.util.List;

/** Actor and effect loaders share one decoded accepted archive during each resource generation. */
public final class BedrockAcceptedResources {

    private static Snapshot snapshot;

    private BedrockAcceptedResources() {}

    /** Decoding accepted assets never requests authentication or a direct Bedrock connection. */
    public static synchronized List<NativeActorLibrary.Layer> layers(final ResourceManager resources) throws IOException {
        if (snapshot == null || snapshot.resources != resources) {
            try {
                snapshot = new Snapshot(resources, read(resources), null);
            } catch (IOException | RuntimeException invalid) {
                snapshot = new Snapshot(resources, List.of(), new IOException("Could not read accepted native resources", invalid));
            }
        }
        if (snapshot.error != null) throw snapshot.error;
        return snapshot.layers;
    }

    private static List<NativeActorLibrary.Layer> read(final ResourceManager resources) throws IOException {
        final var stack = resources.getResourceStack(Identifier.fromNamespaceAndPath("viabedrock", "actor_library.bin"));
        for (int index = stack.size() - 1; index >= 0; index--) {
            final var resource = stack.get(index);
            if (resource.source().location().source() != PackSource.SERVER) continue;
            try (var input = resource.open()) {
                return NativeActorLibrary.decode(input);
            }
        }
        return List.of();
    }

    public static synchronized void clear() {
        snapshot = null;
    }

    private record Snapshot(ResourceManager resources, List<NativeActorLibrary.Layer> layers, IOException error) {}
}

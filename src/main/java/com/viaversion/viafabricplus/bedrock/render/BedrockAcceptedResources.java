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
import java.util.Optional;

/** Actor and effect loaders share one decoded accepted archive during each resource generation. */
public final class BedrockAcceptedResources {

    private static final BedrockAcceptedArchiveCache ARCHIVES = new BedrockAcceptedArchiveCache(
            NativeActorLibrary::decode, 128L << 20, 4, 96 << 20);
    private static Snapshot snapshot;

    private BedrockAcceptedResources() {}

    /** Decoding accepted assets never requests authentication or a direct Bedrock connection. */
    public static List<NativeActorLibrary.Layer> layers(final ResourceManager resources) throws IOException {
        return archive(resources).map(NativeActorLibrary.Archive::layers).orElse(List.of());
    }

    public static synchronized Optional<NativeActorLibrary.Archive> archive(final ResourceManager resources) throws IOException {
        if (snapshot == null || snapshot.resources != resources) {
            try {
                snapshot = new Snapshot(resources, read(resources), null);
            } catch (IOException | RuntimeException invalid) {
                snapshot = new Snapshot(resources, null, new IOException("Could not read accepted native resources", invalid));
            }
        }
        if (snapshot.error != null) throw snapshot.error;
        return Optional.ofNullable(snapshot.archive);
    }

    private static NativeActorLibrary.Archive read(final ResourceManager resources) throws IOException {
        final var stack = resources.getResourceStack(Identifier.fromNamespaceAndPath("viabedrock", "actor_library.bin"));
        for (int index = stack.size() - 1; index >= 0; index--) {
            final var resource = stack.get(index);
            if (resource.source().location().source() != PackSource.SERVER) continue;
            try (var input = resource.open()) {
                return ARCHIVES.decode(input);
            }
        }
        return null;
    }

    public static synchronized void clear() {
        snapshot = null;
    }

    private record Snapshot(ResourceManager resources, NativeActorLibrary.Archive archive, IOException error) {}
}

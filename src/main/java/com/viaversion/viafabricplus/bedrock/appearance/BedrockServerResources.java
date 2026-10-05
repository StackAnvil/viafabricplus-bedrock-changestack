/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.render.BedrockAcceptedResources;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** Shared server graphs, textures, audio and captions use accepted packs and already licensed assets. */
final class BedrockServerResources {
    private static final AtomicLong GENERATION = new AtomicLong();
    private static volatile Snapshot snapshot;

    private BedrockServerResources() {}

    static void clear() { GENERATION.incrementAndGet(); snapshot = null; BedrockAcceptedResources.clear(); }

    static BedrockResourceLibrary library() throws IOException {
        return library(Minecraft.getInstance().getResourceManager(), BedrockBuiltinAssets.loaded(ViaFabricPlusBedrock.impl().account().get()));
    }

    static synchronized BedrockResourceLibrary library(final ResourceManager resources, final BedrockBuiltinAssets.Contents builtin) throws IOException {
        final long generation = GENERATION.get();
        final var layers = BedrockAcceptedResources.layers(resources);
        final var cached = snapshot;
        if (cached != null && cached.generation == generation && cached.layers == layers && cached.builtin == builtin) return cached.library;
        final List<Map<String, byte[]>> packs;
        if (cached != null && cached.generation == generation && cached.layers == layers) packs = cached.packs;
        else packs = NativeActorLibrary.effects(layers);
        final var library = BedrockResourceLibrary.withServerPacks(builtin == null ? null : builtin.library(), packs);
        if (GENERATION.get() == generation) snapshot = new Snapshot(generation, layers, builtin, packs, library);
        return library;
    }

    private record Snapshot(long generation, List<NativeActorLibrary.Layer> layers, BedrockBuiltinAssets.Contents builtin,
                            List<Map<String, byte[]>> packs, BedrockResourceLibrary library) {}
}

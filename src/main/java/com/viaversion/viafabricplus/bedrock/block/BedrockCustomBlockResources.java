/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import com.viaversion.viaversion.libs.gson.JsonParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.raphimc.viabedrock.api.model.CustomBlockProperties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Physical block properties from the accepted, versioned server pack on either connection route. */
public final class BedrockCustomBlockResources extends SimplePreparableReloadListener<BedrockCustomBlockResources.Prepared> {
    private static final Logger LOGGER = LogManager.getLogger("Bedrock custom blocks");
    private static final Identifier LOCATION = Identifier.fromNamespaceAndPath("viabedrock", "custom_blocks.json");
    private static final AtomicReference<State> STATE = new AtomicReference<>(new State(Map.of()));

    public static Map<Integer, CustomBlockProperties> current() {
        return STATE.get().definitions();
    }

    public static void clear() {
        STATE.set(new State(Map.of()));
    }

    @Override
    protected Prepared prepare(final ResourceManager resources, final ProfilerFiller profiler) {
        final State pending = STATE.updateAndGet(current -> new State(current.definitions()));
        final var stack = resources.getResourceStack(LOCATION);
        for (int i = stack.size() - 1; i >= 0; i--) {
            final var resource = stack.get(i);
            if (resource.source().location().source() != PackSource.SERVER) continue;
            try (final var input = resource.open()) {
                final byte[] content = input.readNBytes(CustomBlockProperties.MAX_BYTES + 1);
                if (content.length > CustomBlockProperties.MAX_BYTES) {
                    throw new IOException("Custom block metadata exceeds the byte limit");
                }
                final Map<Integer, CustomBlockProperties> definitions = CustomBlockProperties.decode(
                    JsonParser.parseString(new String(content, StandardCharsets.UTF_8)));
                return new Prepared(pending, definitions);
            } catch (IOException | RuntimeException error) {
                LOGGER.warn("Could not load Bedrock custom block properties", error);
                return new Prepared(pending, Map.of());
            }
        }
        return new Prepared(pending, Map.of());
    }

    @Override
    protected void apply(final Prepared prepared, final ResourceManager resources, final ProfilerFiller profiler) {
        STATE.compareAndSet(prepared.pending(), new State(prepared.definitions()));
    }

    record State(Map<Integer, CustomBlockProperties> definitions) {
    }

    record Prepared(State pending, Map<Integer, CustomBlockProperties> definitions) {
    }
}

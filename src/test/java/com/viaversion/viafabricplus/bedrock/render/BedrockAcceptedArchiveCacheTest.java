/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.raphimc.viabedrock.api.resourcepack.BaseGameVersion;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BedrockAcceptedArchiveCacheTest {
    @Test
    void reloadsReuseDecodedContentWithoutSharingMutableBytesBetweenGenerations() throws Exception {
        final var decodes = new AtomicInteger();
        final var cache = new BedrockAcceptedArchiveCache(input -> {
            decodes.incrementAndGet();
            return archive(input.readAllBytes());
        }, 4096, 2, 64);
        final byte[] encoded = {1, 2, 3};
        final var first = cache.decode(new ByteArrayInputStream(encoded));
        first.layers().getFirst().resources().get("textures/probe.png")[0] = 99;
        final var second = cache.decode(new ByteArrayInputStream(encoded));
        assertEquals(1, decodes.get());
        assertNotSame(first, second);
        assertEquals(first.version(), second.version());
        assertArrayEquals(encoded, second.layers().getFirst().resources().get("textures/probe.png"));
        second.layers().getFirst().resources().get("textures/probe.png")[1] = 99;
        assertArrayEquals(encoded, cache.decode(new ByteArrayInputStream(encoded)).layers().getFirst().resources().get("textures/probe.png"));
        assertEquals(1, decodes.get());
        assertArrayEquals(new byte[]{4}, cache.decode(new ByteArrayInputStream(new byte[]{4})).layers().getFirst().resources().get("textures/probe.png"));
        assertEquals(2, decodes.get());
    }

    @Test
    void entryAndByteBudgetsDoNotRetainUnboundedArchives() throws Exception {
        final var decodes = new AtomicInteger();
        final BedrockAcceptedArchiveCache.Decoder decoder = input -> {
            decodes.incrementAndGet();
            return archive(input.readAllBytes());
        };
        final var oneEntry = new BedrockAcceptedArchiveCache(decoder, 4096, 1, 64);
        for (final int marker : List.of(1, 2, 1)) oneEntry.decode(new ByteArrayInputStream(new byte[]{(byte) marker}));
        assertEquals(3, decodes.get());
        final var noSpace = new BedrockAcceptedArchiveCache(decoder, 1, 2, 64);
        noSpace.decode(new ByteArrayInputStream(new byte[]{3}));
        noSpace.decode(new ByteArrayInputStream(new byte[]{3}));
        assertEquals(5, decodes.get());
    }

    @Test
    void uncacheableLargeInputsReachTheCodecWithoutTruncationAndFailuresCanRetry() throws Exception {
        final var decodes = new AtomicInteger();
        final var cache = new BedrockAcceptedArchiveCache(input -> {
            decodes.incrementAndGet();
            final byte[] bytes = input.readAllBytes();
            if (bytes[0] == 0) throw new IOException("Invalid archive");
            return archive(bytes);
        }, 4096, 2, 2);
        final byte[] large = {1, 2, 3, 4, 5};
        assertArrayEquals(large, cache.decode(new ByteArrayInputStream(large)).layers().getFirst().resources().get("textures/probe.png"));
        cache.decode(new ByteArrayInputStream(large));
        assertEquals(2, decodes.get());
        assertThrows(IOException.class, () -> cache.decode(new ByteArrayInputStream(new byte[]{0})));
        assertThrows(IOException.class, () -> cache.decode(new ByteArrayInputStream(new byte[]{0})));
        assertEquals(4, decodes.get());
    }

    private static NativeActorLibrary.Archive archive(final byte[] bytes) {
        return new NativeActorLibrary.Archive(BaseGameVersion.CURRENT,
                List.of(new NativeActorLibrary.Layer(true, Map.of("textures/probe.png", bytes))));
    }
}

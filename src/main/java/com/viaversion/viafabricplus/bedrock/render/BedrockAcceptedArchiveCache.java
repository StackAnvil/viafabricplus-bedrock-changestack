/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reuses decoded bytes across resource generations without retaining their managers, packs or streams. */
final class BedrockAcceptedArchiveCache {
    private final Decoder decoder;
    private final long budget;
    private final int maxEntries;
    private final int maxEncodedBytes;
    private final Map<String, Entry> entries = new LinkedHashMap<>(4, .75F, true);
    private long retained;

    BedrockAcceptedArchiveCache(final Decoder decoder, final long budget, final int maxEntries, final int maxEncodedBytes) {
        this.decoder = decoder;
        this.budget = budget;
        this.maxEntries = maxEntries;
        this.maxEncodedBytes = maxEncodedBytes;
    }

    synchronized NativeActorLibrary.Archive decode(final InputStream source) throws IOException {
        final byte[] bytes = source.readNBytes(this.maxEncodedBytes + 1);
        if (bytes.length > this.maxEncodedBytes) {
            // This is a cache limit, not an archive admission limit. The codec still sees the complete stream.
            return this.decoder.decode(new SequenceInputStream(new ByteArrayInputStream(bytes), source));
        }
        final String key;
        try {
            key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (final NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
        final Entry cached = this.entries.get(key);
        if (cached != null) {
            return copy(cached.archive);
        }
        final NativeActorLibrary.Archive archive = this.decoder.decode(new ByteArrayInputStream(bytes));
        final long weight = weight(archive);
        if (weight <= this.budget) {
            this.entries.put(key, new Entry(copy(archive), weight));
            this.retained += weight;
            final var eldest = this.entries.values().iterator();
            while (this.retained > this.budget || this.entries.size() > this.maxEntries) {
                this.retained -= eldest.next().weight;
                eldest.remove();
            }
        }
        return archive;
    }

    private static NativeActorLibrary.Archive copy(final NativeActorLibrary.Archive archive) {
        final var layers = new ArrayList<NativeActorLibrary.Layer>(archive.layers().size());
        for (final var layer : archive.layers()) {
            final Map<String, byte[]> files = new LinkedHashMap<>();
            layer.resources().forEach((path, bytes) -> files.put(path, bytes.clone()));
            layers.add(new NativeActorLibrary.Layer(layer.server(), files));
        }
        return new NativeActorLibrary.Archive(archive.version(), layers);
    }

    private static long weight(final NativeActorLibrary.Archive archive) {
        long weight = 256;
        for (final var layer : archive.layers()) {
            weight += 128;
            for (final var entry : layer.resources().entrySet()) {
                weight += 128L + entry.getKey().length() * 2L + entry.getValue().length;
            }
        }
        return weight;
    }

    @FunctionalInterface
    interface Decoder {
        NativeActorLibrary.Archive decode(InputStream input) throws IOException;
    }

    private record Entry(NativeActorLibrary.Archive archive, long weight) { }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.render;

import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.api.resourcepack.BedrockResourcePackPayloads;
import net.raphimc.viabedrock.api.resourcepack.BaseGameVersion;

import java.io.IOException;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reuses one decoded archive across resource generations without retaining their managers, packs or streams.
 * Layer maps are immutable and every consumer reads the byte arrays without writing to them, so generations share
 * the same arrays. A defensive copy per generation kept the whole decoded archive in memory twice.
 */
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

    NativeActorLibrary.Archive decode(final BedrockResourcePackPayloads.Sources sources) throws IOException {
        final BaseGameVersion version;
        try {
            version = BaseGameVersion.parse(sources.baseGameVersion());
        } catch (final IllegalArgumentException invalid) {
            throw new IOException("Invalid Bedrock source base version", invalid);
        }
        return load("packs:" + sources.cacheKey(), () -> new NativeActorLibrary.Archive(version,
                this.decoder.decode(sources)), sources.encodedBytes() <= this.maxEncodedBytes);
    }

    private NativeActorLibrary.Archive load(final String key, final Loader loader, final boolean cacheable) throws IOException {
        if (!cacheable) return loader.load();
        synchronized (this.entries) {
            final Entry cached = this.entries.get(key);
            if (cached != null) return cached.archive;
        }
        final NativeActorLibrary.Archive archive = loader.load();
        final long weight = weight(archive);
        if (weight > this.budget) return archive;
        synchronized (this.entries) {
            // Another consumer can finish decoding the same pack while we are outside the lock.
            final Entry cached = this.entries.get(key);
            if (cached != null) return cached.archive;
            this.entries.put(key, new Entry(archive, weight));
            this.retained += weight;
            final var eldest = this.entries.values().iterator();
            while (this.retained > this.budget || this.entries.size() > this.maxEntries) {
                this.retained -= eldest.next().weight;
                eldest.remove();
            }
        }
        return archive;
    }

    private static long weight(final NativeActorLibrary.Archive archive) {
        long weight = 256;
        final Map<byte[], Boolean> counted = new IdentityHashMap<>();
        for (final var layer : archive.layers()) {
            weight += 128L + layer.selectedSubpack().length() * 2L;
            final var views = layer.resources() == layer.sourceResources() ? List.of(layer.resources()) : List.of(layer.resources(), layer.sourceResources());
            for (final var files : views) {
                for (final var entry : files.entrySet()) {
                    weight += 128L + entry.getKey().length() * 2L;
                    if (counted.put(entry.getValue(), Boolean.TRUE) == null) weight += entry.getValue().length;
                }
            }
        }
        return weight;
    }

    @FunctionalInterface
    private interface Loader {
        NativeActorLibrary.Archive load() throws IOException;
    }

    @FunctionalInterface
    interface Decoder {
        List<NativeActorLibrary.Layer> decode(BedrockResourcePackPayloads.Sources sources) throws IOException;
    }

    private record Entry(NativeActorLibrary.Archive archive, long weight) { }
}

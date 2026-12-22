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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import net.pistonmaster.cubeconverter.particle.ParticleEvents;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Comparator;
import java.util.function.Consumer;

/** Event times retain native float-to-nanosecond conversion and half-open update intervals. */
record BedrockParticleLifetimeEvents(List<String> creation, List<String> expiration, List<Timed> timeline) {
    static BedrockParticleLifetimeEvents read(final JsonObject value) throws IOException {
        return read(value, Set.of("creation_event", "expiration_event", "timeline"));
    }

    static BedrockParticleLifetimeEvents read(final JsonObject value, final Set<String> fields) throws IOException {
        for (final String field : value.keySet())
            if (!fields.contains(field))
                throw new IOException("Unsupported particle lifetime event field: " + field);
        if (value.has("timeline") && (!value.get("timeline").isJsonObject() || value.getAsJsonObject("timeline").size() > 256))
            throw new IOException("Invalid particle event timeline");
        try {
            final var events = ParticleEvents.lifetime(GsonTrees.toViaVersion(value).getAsJsonObject());
            // The client dispatches crossed keys in lexical order, including "10" before "2".
            final var ordered = new ArrayList<>(events.timeline());
            ordered.sort(Comparator.comparing(ParticleEvents.Timed::key));
            final List<Timed> times = new ArrayList<>();
            for (var event : ordered) {
                if (event.seconds() > 1_000_000) throw new IOException("Invalid particle event time");
                times.add(new Timed(BedrockParticleLifetime.duration(event.seconds()), checked(event.names())));
            }
            return new BedrockParticleLifetimeEvents(checked(events.creation()), checked(events.expiration()), List.copyOf(times));
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid particle lifetime events", invalid);
        }
    }

    void advance(final long previous, final long current, final Consumer<List<String>> sink) {
        for (final Timed event : this.timeline)
            if (previous <= event.nanos && event.nanos < current) sink.accept(event.names);
    }

    static List<String> names(final JsonElement value) throws IOException {
        if (value == null) return List.of();
        try {
            return checked(ParticleEvents.names(GsonTrees.toViaVersion(value)));
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid particle event names", invalid);
        }
    }

    private static List<String> checked(final List<String> names) throws IOException {
        if (names.size() > 256 || names.stream().anyMatch(name -> name.length() > 256))
            throw new IOException("Particle event list exceeds its limit");
        return names;
    }

    record Timed(long nanos, List<String> names) {}
}

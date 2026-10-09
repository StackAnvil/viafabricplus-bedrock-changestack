/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Plays resolved authored alpha tracks, restarting a visual branch when it becomes active again. */
public final class NativeUiAnimations {
    private final Map<NativeUiScene.Node, Entry> entries = new IdentityHashMap<>();
    private long frame;

    public void beginFrame() { this.frame++; }

    public NativeUiPresentation.Opacity opacity(final NativeUiScene.Node node, final long now) {
        final Entry entry = this.entries.computeIfAbsent(node, value -> new Entry(tracks(value), value.properties().has("alpha_sequence")));
        final float base = Math.clamp(node.number("alpha", 1), 0, 1);
        if (entry.tracks.isEmpty()) return new NativeUiPresentation.Opacity(base, base);
        if (entry.lastFrame != this.frame && entry.lastFrame != this.frame - 1) entry.started = now;
        entry.lastFrame = this.frame;
        return sample(entry, base, (now - entry.started) / 1_000_000_000D);
    }

    /** HUD title updates keep their original title clock when only the subtitle changes. */
    public NativeUiPresentation.Opacity opacityAt(final NativeUiScene.Node node, final long elapsed) {
        final Entry entry = this.entries.computeIfAbsent(node, value -> new Entry(tracks(value), value.properties().has("alpha_sequence")));
        return sample(entry, Math.clamp(node.number("alpha", 1), 0, 1), elapsed / 1_000_000_000D);
    }

    private static NativeUiPresentation.Opacity sample(final Entry entry, final float base, final double elapsed) {
        float current = entry.sequential && !entry.tracks.isEmpty() ? entry.tracks.getFirst().from : base;
        float potential = base;
        for (final Track track : entry.tracks) {
            if (!entry.sequential || elapsed >= track.delay) current = track.value(elapsed);
            potential = Math.max(potential, Math.max(track.from, track.to));
        }
        return new NativeUiPresentation.Opacity(Math.clamp(current, 0, 1), Math.clamp(potential, 0, 1));
    }

    private static List<Track> tracks(final NativeUiScene.Node node) {
        final boolean sequential = node.properties().has("alpha_sequence");
        final var values = node.properties().getAsJsonArray(sequential ? "alpha_sequence" : "animation_tracks");
        if (values == null) return List.of();
        final List<Track> tracks = new ArrayList<>();
        float delay = 0, previous = 1;
        for (final var value : values) {
            final JsonObject track = value.getAsJsonObject();
            final String type = NativeUiScene.string(track, "anim_type", "");
            if (!type.equals("alpha") && !(sequential && type.equals("wait"))) continue;
            final float duration = Math.clamp(number(track, "duration", 0), 0, 3600);
            final float from = type.equals("wait") ? previous : number(track, "from", 1);
            final float to = type.equals("wait") ? previous : number(track, "to", 1);
            tracks.add(new Track(from, to, duration, sequential ? delay
                : Math.clamp(number(track, "delay", number(track, "start_delay", 0)), 0, 3600), NativeUiScene.string(track, "easing", "linear")));
            delay += duration;
            previous = to;
        }
        return List.copyOf(tracks);
    }

    private static float number(final JsonObject value, final String key, final float fallback) {
        if (!value.has(key) || value.get(key).isJsonNull()) return fallback;
        final float number = value.get(key).getAsFloat();
        if (!Float.isFinite(number)) throw new IllegalArgumentException("Non-finite native UI animation");
        return number;
    }

    private static final class Entry {
        final List<Track> tracks;
        final boolean sequential;
        long started;
        long lastFrame = Long.MIN_VALUE;
        Entry(final List<Track> tracks, final boolean sequential) { this.tracks = tracks; this.sequential = sequential; }
    }

    public record Track(float from, float to, float duration, float delay, String easing) {
        public float value(final double elapsed) {
            final float progress = duration > 0 ? (float) Math.clamp((elapsed - delay) / duration, 0, 1)
                : elapsed < delay ? 0 : 1;
            return this.from + (this.to - this.from) * ease(this.easing, progress);
        }
    }

    private static float ease(final String easing, final float progress) {
        if (easing.equals("linear")) return progress;
        if (easing.equals("in_expo")) return progress == 0 ? 0 : (float) Math.pow(2, 10 * progress - 10);
        final int power = easing.endsWith("quad") ? 2 : easing.endsWith("cubic") ? 3
            : easing.endsWith("quart") ? 4 : easing.endsWith("quint") ? 5 : 0;
        if (power == 0) throw new IllegalArgumentException("Unsupported native UI animation easing");
        if (easing.startsWith("in_out_")) return progress < .5F ? power(2 * progress, power) / 2
            : 1 - power(2 * (1 - progress), power) / 2;
        if (easing.startsWith("out_")) return 1 - power(1 - progress, power);
        if (easing.startsWith("in_")) return power(progress, power);
        throw new IllegalArgumentException("Unsupported native UI animation easing");
    }

    private static float power(final float value, final int exponent) {
        float result = 1;
        for (int i = 0; i < exponent; i++) result *= value;
        return result;
    }
}

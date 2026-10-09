/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import net.raphimc.viabedrock.api.model.CameraEase;

/** Per-control animation managers with native next-track and play/reset event semantics. */
public final class NativeUiAnimations {
    private final Map<NativeUiScene.Node, Entry> entries = new IdentityHashMap<>();
    private final BiPredicate<NativeUiScene.Node, String> destroy;
    private long layoutRevision;

    public long layoutRevision() { return this.layoutRevision; }

    void reconcile(final Map<NativeUiScene.Node, NativeUiScene.Node> replacements, final long now) {
        final Map<NativeUiScene.Node, Entry> retained = new IdentityHashMap<>();
        for (final var replacement : replacements.entrySet()) {
            final var node = replacement.getValue();
            final Entry previous = this.entries.get(replacement.getKey());
            final Entry entry;
            if (previous != null && java.util.Objects.equals(previous.node.properties().get("animation_program"), node.properties().get("animation_program"))) {
                previous.advance(now);
                previous.node = node;
                if (previous.definitions.stream().noneMatch(definition -> definition.alpha))
                    previous.current = previous.potential = Math.clamp(node.number("alpha", 1), 0, 1);
                entry = previous;
            } else entry = new Entry(node, now);
            retained.put(node, entry);
        }
        this.entries.clear();
        this.entries.putAll(retained);
        this.layoutRevision++;
    }

    NativeUiDimension dimension(final NativeUiScene.Node node, final String property, final int axis) {
        final Entry entry = this.entries.get(node);
        if (entry == null) return null;
        final Vector vector = switch (property) {
            case "size" -> entry.size;
            case "offset" -> entry.offset;
            default -> null;
        };
        return vector == null ? null : axis == 0 ? vector.x : vector.y;
    }

    NativeUiColor color(final NativeUiScene.Node node) {
        final Entry entry = this.entries.get(node);
        return entry == null ? null : entry.color;
    }

    public NativeUiAnimations() { this((node, name) -> false); }

    NativeUiAnimations(final BiPredicate<NativeUiScene.Node, String> destroy) { this.destroy = destroy; }

    public NativeUiPresentation.Opacity opacity(final NativeUiScene.Node node, final long now) {
        final Entry entry = this.entries.computeIfAbsent(node, value -> new Entry(value, now));
        entry.rendered();
        entry.advance(now);
        return entry.opacity();
    }

    /** HUD replacements retain their elapsed title clock rather than using the scene's creation time. */
    public NativeUiPresentation.Opacity opacityAt(final NativeUiScene.Node node, final long elapsed) {
        final Entry entry = this.entries.computeIfAbsent(node, value -> new Entry(value, 0));
        entry.rendered();
        entry.advance(elapsed);
        return entry.opacity();
    }

    void advance(final NativeUiScene.Node node, final long elapsed) {
        this.entries.computeIfAbsent(node, value -> new Entry(value, 0)).advance(elapsed);
        for (final var child : node.children()) advance(child, elapsed);
    }

    /** Events affect the receiving control and its descendants, not unrelated scrolling panels. */
    public void event(final NativeUiScene.Node node, final String event, final long now) {
        final Entry entry = this.entries.computeIfAbsent(node, value -> new Entry(value, now));
        entry.advance(now);
        entry.event(event);
        for (final var child : node.children()) event(child, event, now);
    }

    private final class Entry {
        NativeUiScene.Node node;
        final List<Definition> definitions = new ArrayList<>();
        final List<Integer> active = new ArrayList<>();
        final float[] times;
        final State[] states;
        Vector size, offset;
        NativeUiColor color;
        float current;
        float potential;
        boolean rendered;
        long last;

        Entry(final NativeUiScene.Node node, final long now) {
            this.node = node;
            this.last = now;
            this.current = this.potential = Math.clamp(node.number("alpha", 1), 0, 1);
            final JsonObject program = node.properties().getAsJsonObject("animation_program");
            if (program != null) {
                for (final var value : program.getAsJsonArray("tracks")) {
                    final Definition definition = new Definition(value.getAsJsonObject());
                    this.definitions.add(definition);
                    if (definition.alpha) this.potential = Math.max(this.potential, Math.max(definition.track.from, definition.track.to));
                }
                for (final var root : program.getAsJsonArray("roots")) this.active.add(root.getAsInt());
            }
            this.times = new float[this.definitions.size()];
            this.states = new State[this.definitions.size()];
            for (int i = 0; i < this.definitions.size(); i++) {
                final var definition = this.definitions.get(i);
                if (definition.next < -1 || definition.next >= this.definitions.size()) throw new IllegalArgumentException("Invalid UI animation successor");
                this.states[i] = initial(definition);
            }
            for (final int root : this.active) {
                if (root < 0 || root >= this.definitions.size()) throw new IllegalArgumentException("Invalid UI animation root");
                final var definition = this.definitions.get(root);
                sample(definition, 0, true);
            }
        }

        State initial(final Definition definition) {
            return !definition.play.isEmpty() ? State.EVENT : definition.waitForRender && !this.rendered ? State.RENDER : State.PLAYING;
        }

        void rendered() {
            this.rendered = true;
            for (int i = 0; i < this.states.length; i++) if (this.states[i] == State.RENDER) this.states[i] = State.PLAYING;
        }

        void event(final String event) {
            for (final int index : List.copyOf(this.active)) {
                final var definition = this.definitions.get(index);
                if (!definition.play.isEmpty() && definition.play.equals(event)) {
                    this.states[index] = definition.waitForRender && !this.rendered ? State.RENDER : State.PLAYING;
                } else if (!definition.reset.isEmpty() && definition.reset.equals(event)) {
                    this.times[index] = 0;
                    this.states[index] = initial(definition);
                    sample(definition, 0, true);
                }
            }
        }

        void advance(final long now) {
            // Java partial ticks can retreat during a pause; native frame deltas never rewind.
            if (now < this.last) return;
            final float delta = (float) ((now - this.last) / 1_000_000_000D);
            this.last = now;
            final var next = new ArrayDeque<Step>();
            final var events = new ArrayList<String>();
            // Native managers update all current tracks before processing their queued successors.
            for (final int index : List.copyOf(this.active)) update(index, delta, next, events);
            int transitions = 0;
            while (!next.isEmpty()) {
                if (++transitions > 65536) throw new IllegalArgumentException("UI animation chain does not settle in this frame");
                final var step = next.removeFirst();
                this.active.add(step.index);
                update(step.index, step.delta, next, events);
            }
            for (final var event : events) event(event);
        }

        void update(final int index, final float delta, final ArrayDeque<Step> next, final List<String> events) {
            if (this.states[index] != State.PLAYING) return;
            final var definition = this.definitions.get(index);
            // Native color tracks require an image component; absent components finish without consuming time.
            final boolean applicable = definition.colorFrom == null || this.node.type().equals("image");
            if (applicable) this.times[index] += delta;
            final float elapsed = this.times[index];
            if (applicable) sample(definition, elapsed, false);
            if (applicable && elapsed < definition.track.delay + Math.max(.01F, definition.track.duration)) return;
            this.active.remove(Integer.valueOf(index));
            if (!definition.destroy.isEmpty() && NativeUiAnimations.this.destroy.test(this.node, definition.destroy)) {
                NativeUiAnimations.this.layoutRevision++;
                if (!definition.end.isEmpty()) events.add(definition.end);
                return;
            }
            if (definition.next >= 0) {
                this.times[definition.next] = 0;
                next.addLast(new Step(definition.next, Math.max(0, elapsed - definition.track.delay - definition.track.duration)));
            } else if (!definition.end.isEmpty()) events.add(definition.end);
        }

        void sample(final Definition definition, final float elapsed, final boolean reset) {
            if (definition.alpha) this.current = reset ? definition.track.from : definition.track.value(elapsed);
            if (definition.colorFrom != null && this.node.type().equals("image"))
                this.color = reset ? definition.colorFrom : definition.colorFrom.interpolate(definition.colorTo, definition.track.factor(elapsed));
            if (definition.from == null) return;
            final Vector value = reset ? definition.from : definition.from.interpolate(definition.to, definition.track.factor(elapsed));
            final Vector previous = definition.type.equals("size") ? this.size : this.offset;
            if (!value.equals(previous)) {
                if (definition.type.equals("size")) this.size = value;
                else this.offset = value;
                NativeUiAnimations.this.layoutRevision++;
            }
        }

        NativeUiPresentation.Opacity opacity() {
            return new NativeUiPresentation.Opacity(Math.clamp(this.current, 0, 1), Math.clamp(this.potential, 0, 1));
        }
    }

    private enum State { PLAYING, EVENT, RENDER }
    private record Step(int index, float delta) {}

    private static final class Definition {
        final Track track;
        final String type;
        final Vector from, to;
        final NativeUiColor colorFrom, colorTo;
        final boolean alpha;
        final boolean waitForRender;
        final int next;
        final String play, reset, end, destroy;

        Definition(final JsonObject value) {
            this.type = NativeUiScene.string(value, "anim_type", "");
            this.alpha = this.type.equals("alpha");
            this.colorFrom = this.type.equals("color") ? NativeUiColor.parse(value.get("from")) : null;
            this.colorTo = this.type.equals("color") ? NativeUiColor.parse(value.get("to")) : null;
            final boolean vector = this.type.equals("size") || this.type.equals("offset");
            this.from = vector ? Vector.parse(value.get("from")) : null;
            this.to = vector ? Vector.parse(value.get("to")) : null;
            this.track = new Track(this.alpha ? number(value, "from", 1) : 1, this.alpha ? number(value, "to", 1) : 1, number(value, "duration", 0),
                number(value, "delay", number(value, "start_delay", 0)), NativeUiScene.string(value, "easing", "linear"));
            this.next = value.has("next_index") ? value.get("next_index").getAsInt() : -1;
            this.play = NativeUiScene.string(value, "play_event", "");
            this.reset = NativeUiScene.string(value, "reset_event", "");
            this.end = NativeUiScene.string(value, "end_event", "");
            this.destroy = NativeUiScene.string(value, "destroy_at_end", "");
            this.waitForRender = value.has("wait_until_rendered_to_play") && !value.get("wait_until_rendered_to_play").isJsonNull() && value.get("wait_until_rendered_to_play").getAsBoolean();
        }
    }

    private static float number(final JsonObject value, final String key, final float fallback) {
        if (!value.has(key) || value.get(key).isJsonNull()) return fallback;
        final float number = value.get(key).getAsFloat();
        if (!Float.isFinite(number)) throw new IllegalArgumentException("Non-finite native UI animation");
        return number;
    }

    public record Track(float from, float to, float duration, float delay, String easing) {
        public float value(final double elapsed) {
            // The target updater divides by max(duration, 0.01), including zero-duration tracks.
            return this.from + (this.to - this.from) * factor(elapsed);
        }

        float factor(final double elapsed) {
            final float progress = (float) Math.clamp((elapsed - delay) / Math.max(.01F, duration), 0, 1);
            return CameraEase.fromName(this.easing).factor(progress);
        }
    }

    private record Vector(NativeUiDimension x, NativeUiDimension y) {
        static Vector parse(final JsonElement value) {
            if (value == null || value.isJsonNull()) return new Vector(new NativeUiDimension(List.of()), new NativeUiDimension(List.of()));
            if (!value.isJsonArray() || value.getAsJsonArray().size() != 2) throw new IllegalArgumentException("Invalid UI vector animation endpoint");
            return new Vector(NativeUiDimension.parse(value.getAsJsonArray().get(0)), NativeUiDimension.parse(value.getAsJsonArray().get(1)));
        }

        Vector interpolate(final Vector to, final float factor) {
            return new Vector(this.x.interpolate(to.x, factor), this.y.interpolate(to.y, factor));
        }
    }
}

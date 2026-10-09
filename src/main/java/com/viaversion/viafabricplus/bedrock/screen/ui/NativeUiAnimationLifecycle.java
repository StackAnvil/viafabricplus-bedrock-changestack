/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** Applies authored animation destruction to the resolved control tree. */
final class NativeUiAnimationLifecycle {
    private final NativeUiScene.Node root;
    private final List<Destruction> pending = new ArrayList<>();

    NativeUiAnimationLifecycle(final NativeUiScene.Node root) {
        this.root = root;
        collect(root, List.of());
    }

    void advance(final long elapsedNanos) {
        final double seconds = elapsedNanos / 1_000_000_000D;
        this.pending.removeIf(event -> {
            if (seconds < event.seconds) return false;
            event.target.properties().addProperty("ignored", true);
            return true;
        });
    }

    boolean active() { return active(this.root); }

    private static boolean active(final NativeUiScene.Node node) {
        if (node.flag("ignored", false) || !node.flag("visible", true)) return false;
        if (!node.string("factory_name", "").isEmpty()) return node.children().stream().anyMatch(NativeUiAnimationLifecycle::visible);
        return node.children().isEmpty() || node.children().stream().anyMatch(NativeUiAnimationLifecycle::active);
    }

    private static boolean visible(final NativeUiScene.Node node) {
        return !node.flag("ignored", false) && node.flag("visible", true);
    }

    private void collect(final NativeUiScene.Node node, final List<NativeUiScene.Node> ancestors) {
        final var path = new ArrayList<>(ancestors);
        path.add(node);
        tracks(node.properties().getAsJsonArray("alpha_sequence"), true, path);
        tracks(node.properties().getAsJsonArray("animation_tracks"), false, path);
        for (final var child : node.children()) collect(child, path);
    }

    private void tracks(final JsonArray tracks, final boolean sequential, final List<NativeUiScene.Node> path) {
        if (tracks == null) return;
        double elapsed = 0;
        for (final var value : tracks) {
            final var track = value.getAsJsonObject();
            final String type = NativeUiScene.string(track, "anim_type", "");
            if (!type.equals("alpha") && !type.equals("wait")) continue;
            final double duration = seconds(track, "duration");
            final double end = (sequential ? elapsed : seconds(track, track.has("delay") ? "delay" : "start_delay")) + duration;
            final String target = NativeUiScene.string(track, "destroy_at_end", "");
            if (!target.isEmpty()) {
                final var control = target(path, target);
                if (control != null) this.pending.add(new Destruction(control, end));
            }
            if (sequential) elapsed = end;
        }
    }

    private static double seconds(final JsonObject track, final String property) {
        if (!track.has(property) || track.get(property).isJsonNull()) return 0;
        final double seconds = track.get(property).getAsDouble();
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid native UI animation duration");
        return seconds;
    }

    private static NativeUiScene.Node target(final List<NativeUiScene.Node> path, final String name) {
        for (int i = path.size() - 1; i >= 0; i--) {
            final var node = path.get(i);
            if (matches(node, name)) return node;
        }
        for (int i = path.size() - 1; i >= 0; i--) {
            final var found = descendant(path.get(i), name);
            if (found != null) return found;
        }
        return null;
    }

    private static NativeUiScene.Node descendant(final NativeUiScene.Node node, final String name) {
        if (matches(node, name)) return node;
        for (final var child : node.children()) {
            final var found = descendant(child, name);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean matches(final NativeUiScene.Node node, final String name) {
        return node.name().equals(name) || node.name().endsWith("." + name);
    }

    private record Destruction(NativeUiScene.Node target, double seconds) {}
}

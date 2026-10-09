/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Applies authored animation destruction to the resolved control tree. */
final class NativeUiAnimationLifecycle {
    private final NativeUiScene.Node root;
    private final NativeUiAnimations animations;
    private final Map<NativeUiScene.Node, List<NativeUiScene.Node>> paths = new IdentityHashMap<>();

    NativeUiAnimationLifecycle(final NativeUiScene.Node root) {
        this.root = root;
        collect(root, List.of());
        this.animations = new NativeUiAnimations((node, name) -> {
            final var control = target(this.paths.get(node), name);
            if (control == null) return false;
            control.properties().addProperty("ignored", true);
            return true;
        });
    }

    void advance(final long elapsedNanos) {
        this.animations.advance(this.root, elapsedNanos);
    }

    NativeUiAnimations animations() { return this.animations; }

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
        this.paths.put(node, List.copyOf(path));
        for (final var child : node.children()) collect(child, path);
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
}

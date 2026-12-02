/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import java.util.List;
import java.util.Set;
import java.util.Map;
import net.raphimc.viabedrock.api.model.NativeHudMessage;

/** One factory instance and its clock; scene replacement does not revive an expired title. */
final class NativeHudOverlayState {
    private final boolean retainExpired;
    private final Set<String> renderers;
    private NativeUiScene scene;
    private NativeUiAnimations animations;
    private NativeUiAnimationLifecycle lifecycle;
    private long elapsed;
    private int lifetime;
    private NativeUiLayout.Box layout;
    private List<NativeUiPresentation.Draw> draws;
    private NativeUiLayout.Box drawsLayout;
    private long drawsRevision;
    private NativeUiLayout.Metrics metrics;
    private int width, height;
    private long layoutRevision, imageRevision;

    NativeHudOverlayState() { this(false); }

    NativeHudOverlayState(final boolean retainExpired) { this(retainExpired, Set.of()); }

    NativeHudOverlayState(final boolean retainExpired, final Set<String> renderers) {
        this.retainExpired = retainExpired;
        this.renderers = renderers;
    }

    boolean accept(final NativeHudMessage message) {
        if (message.scene().isEmpty()) { clear(); return true; }
        if (!message.restart() && !active() && !this.retainExpired) return false;
        final var next = NativeUiScene.parse(message.scene(), this.renderers);
        if (message.restart() || this.lifecycle == null) {
            this.elapsed = 0;
            this.lifecycle = new NativeUiAnimationLifecycle(next.root());
        } else this.lifecycle.replaceRoot(next.root(), time(0));
        this.scene = next;
        this.lifetime = message.ticks();
        this.animations = this.lifecycle.animations();
        this.lifecycle.advance(time(0));
        this.layout = null;
        if (!active() && !this.retainExpired) clear();
        return true;
    }

    boolean active() { return this.scene != null && (this.lifetime == NativeHudMessage.ANIMATION_LIFETIME ? this.lifecycle.active() : this.elapsed < this.lifetime); }
    NativeUiScene scene() { return this.scene; }
    NativeUiAnimations animations() { return this.animations; }
    long time(final float partialTick) { return (long) ((this.elapsed + partialTick) * 50_000_000D); }

    NativeUiLayout.Box layout(final NativeUiLayout.Metrics metrics, final int width, final int height, final long imageRevision) {
        if (this.layout == null || this.metrics != metrics || this.width != width || this.height != height
                || this.layoutRevision != this.animations.layoutRevision() || this.imageRevision != imageRevision) {
            this.layout = new NativeUiLayout(metrics, this.animations).layout(this.scene.root(), width, height, Map.of());
            this.metrics = metrics;
            this.width = width;
            this.height = height;
            this.layoutRevision = this.animations.layoutRevision();
            this.imageRevision = imageRevision;
        }
        return this.layout;
    }

    /** The painter list for a layout. It changes only with the layout or an animated opacity. */
    List<NativeUiPresentation.Draw> draws(final NativeUiLayout.Box layout, final long now) {
        final long revision = this.animations.opacityRevision();
        if (this.draws == null || this.drawsLayout != layout || this.drawsRevision != revision) {
            this.draws = NativeUiPresentation.draws(layout, _ -> false, node -> this.animations.opacityAt(node, now));
            this.drawsLayout = layout;
            // Collecting can start a first-render track, which belongs to the list it just produced.
            this.drawsRevision = this.animations.opacityRevision();
        }
        return this.draws;
    }

    void tick() {
        if (this.scene == null) return;
        this.elapsed++;
        this.lifecycle.advance(time(0));
        if (!active() && !this.retainExpired) clear();
    }
    void clear() { this.scene = null; this.animations = null; this.lifecycle = null; this.layout = null; this.draws = null; this.drawsLayout = null; this.metrics = null; this.elapsed = 0; this.lifetime = 0; }
}

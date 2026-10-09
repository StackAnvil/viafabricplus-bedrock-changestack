/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import java.util.Set;
import net.raphimc.viabedrock.api.model.NativeHudMessage;

/** One factory instance and its clock; scene replacement does not revive an expired title. */
final class NativeHudOverlayState {
    private NativeUiScene scene;
    private NativeUiAnimations animations;
    private NativeUiAnimationLifecycle lifecycle;
    private long elapsed;
    private int lifetime;

    boolean accept(final NativeHudMessage message) {
        if (message.scene().isEmpty()) { clear(); return true; }
        if (!message.restart() && !active()) return false;
        final var next = NativeUiScene.parse(message.scene(), Set.of());
        if (message.restart()) this.elapsed = 0;
        this.scene = next;
        this.lifetime = message.ticks();
        this.lifecycle = new NativeUiAnimationLifecycle(next.root());
        this.animations = this.lifecycle.animations();
        this.lifecycle.advance(time(0));
        if (!active()) clear();
        return true;
    }

    boolean active() { return this.scene != null && (this.lifetime == NativeHudMessage.ANIMATION_LIFETIME ? this.lifecycle.active() : this.elapsed < this.lifetime); }
    NativeUiScene scene() { return this.scene; }
    NativeUiAnimations animations() { return this.animations; }
    long time(final float partialTick) { return (long) ((this.elapsed + partialTick) * 50_000_000D); }

    void tick() {
        if (this.scene == null) return;
        this.elapsed++;
        this.lifecycle.advance(time(0));
        if (!active()) clear();
    }
    void clear() { this.scene = null; this.animations = null; this.lifecycle = null; this.elapsed = 0; this.lifetime = 0; }
}

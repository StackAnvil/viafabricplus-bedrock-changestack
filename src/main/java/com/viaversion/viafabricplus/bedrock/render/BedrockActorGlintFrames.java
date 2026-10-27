/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/** Immutable extraction-frame inputs, independent of entity age and shared material caches. */
public final class BedrockActorGlintFrames {
    private static final long STARTED = System.nanoTime();
    private static volatile Frame current;

    private BedrockActorGlintFrames() {}

    /** The local render clock continues through menus, resource replacement and world-time corrections. */
    public static Frame begin(final float speed, final float strength) {
        return begin((System.nanoTime() - STARTED) / 1_000_000_000F, speed, strength);
    }

    static Frame begin(final float seconds, final float speed, final float strength) {
        final var frame = new Frame(seconds, speed, strength);
        current = frame;
        return frame;
    }

    public static Frame current() { return current; }

    public static void clear() { current = null; }

    public record Frame(float seconds, float speed, float strength) {
        /** Draw lighting is sampled from each vertex's actual lightmap by the frame-glint pipeline. */
        public BedrockActorGlint sample(final boolean nether, final float scaleU, final float scaleV) {
            return BedrockActorGlint.sample(this.seconds, this.speed, this.strength, scaleU, scaleV,
                    1F, 1F, 1F, nether ? -1F : 1F);
        }
    }
}

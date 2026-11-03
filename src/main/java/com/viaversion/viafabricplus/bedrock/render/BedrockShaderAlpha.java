/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/** The material of the GPU pipeline being bound, rather than the shared shader program. */
public final class BedrockShaderAlpha {
    public static final float OPAQUE_REFERENCE = -1F;
    private static final ThreadLocal<State> REFERENCE = ThreadLocal.withInitial(State::new);

    private BedrockShaderAlpha() {}

    public static float reference(final float fallback) {
        final float value = REFERENCE.get().reference;
        return Float.isNaN(value) ? fallback : value;
    }

    public static void bind(final float reference, final Runnable action) {
        bind(reference, false, action);
    }

    public static boolean masked() { return REFERENCE.get().masked; }
    public static boolean playerFade() { return REFERENCE.get().playerFade; }

    public static void bind(final float reference, final boolean masked, final Runnable action) {
        bind(reference, masked, false, action);
    }

    public static void bind(final float reference, final boolean masked, final boolean playerFade, final Runnable action) {
        final State current = REFERENCE.get();
        final float previous = current.reference;
        final boolean previousMask = current.masked;
        final boolean previousFade = current.playerFade;
        current.reference = reference;
        current.masked = masked;
        current.playerFade = playerFade;
        try {
            action.run();
        } finally {
            current.reference = previous;
            current.masked = previousMask;
            current.playerFade = previousFade;
        }
    }
    private static final class State {
        private float reference = Float.NaN;
        private boolean masked;
        private boolean playerFade;
    }
}

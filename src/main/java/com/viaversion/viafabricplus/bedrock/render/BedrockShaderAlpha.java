/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/** The material of the GPU pipeline being bound, rather than the shared shader program. */
public final class BedrockShaderAlpha {
    private static final ThreadLocal<float[]> REFERENCE = ThreadLocal.withInitial(() -> new float[] {Float.NaN});

    private BedrockShaderAlpha() {}

    public static float reference(final float fallback) {
        final float value = REFERENCE.get()[0];
        return Float.isNaN(value) ? fallback : value;
    }

    public static void bind(final float reference, final Runnable action) {
        final float[] current = REFERENCE.get();
        final float previous = current[0];
        current[0] = reference;
        try {
            action.run();
        } finally {
            current[0] = previous;
        }
    }
}

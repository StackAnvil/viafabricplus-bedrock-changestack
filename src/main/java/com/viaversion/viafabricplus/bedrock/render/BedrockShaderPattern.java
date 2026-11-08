/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/** Supplies the prepared draw's pattern inputs to shared shader-pack programs. */
public final class BedrockShaderPattern {
    private static final ThreadLocal<BedrockActorPattern> CURRENT = new ThreadLocal<>();

    private BedrockShaderPattern() {}

    public static BedrockActorPattern current() { return CURRENT.get(); }

    public static void bind(final BedrockActorPattern pattern, final Runnable draw) {
        final var previous = CURRENT.get();
        if (pattern == null) CURRENT.remove();
        else CURRENT.set(pattern);
        try { draw.run(); }
        finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }
}

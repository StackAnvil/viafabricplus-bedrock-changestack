/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/** Scopes immutable sampled tint to the prepared draw that binds a shared shader program. */
public final class BedrockShaderTint {
    private static final ThreadLocal<BedrockActorTint> CURRENT = new ThreadLocal<>();

    private BedrockShaderTint() {}

    public static BedrockActorTint current() { return CURRENT.get(); }

    public static void bind(final BedrockActorTint tint, final Runnable draw) {
        final BedrockActorTint previous = CURRENT.get();
        if (tint == null) CURRENT.remove();
        else CURRENT.set(tint);
        try { draw.run(); }
        finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }
}

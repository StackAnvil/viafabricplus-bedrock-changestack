/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Camera-space root for the converted actor hierarchy, whose vertices use sixteen pixels per block. */
final class BedrockFirstPersonActor {
    private BedrockFirstPersonActor() {}

    static Matrix4f root(final float heightOffset, final float modelScale, final Vector3f scriptScale,
                         final boolean skipOffset) {
        final var matrix = new Matrix4f().translation(0, -heightOffset, 0)
                .scale(scriptScale.x, -scriptScale.y, -scriptScale.z);
        if (!skipOffset) matrix.translate(0, modelScale * -24F - 1F / 128F, 0);
        return matrix.scale(modelScale * 16F);
    }
}

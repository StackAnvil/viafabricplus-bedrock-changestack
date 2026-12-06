/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Sodium's section vertices bypass {@code BufferBuilder}. Its encoder adds the same half-texel offset as Java's
 * sampler and clamps to the edge texel centers, so the Java remap gives the same level / 15 sample. Iris keeps this
 * format while shaders are off.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.impl.CompactChunkVertex", remap = false)
public abstract class MixinSodiumTerrainLightCoords {
    @ModifyVariable(method = "encodeLight(I)I", at = @At("HEAD"), argsOnly = true)
    private static int nativeSampleCoords(final int lightCoords) {
        return BedrockTerrainLight.active() ? BedrockTerrainLight.sampleCoords(lightCoords) : lightCoords;
    }
}

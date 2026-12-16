/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Sodium's chunk shaders also sample the light image per vertex; draw with the per-fragment variant instead. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.shader.SodiumTerrainPipelines", remap = false)
public abstract class MixinSodiumTerrainPixelLight {
    @ModifyReturnValue(method = "compileProgram", at = @At("RETURN"))
    private static RenderPipeline nativePixelLight(final RenderPipeline pipeline) {
        return BedrockTerrainPipelines.select(pipeline);
    }
}

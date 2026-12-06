/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainPipelines;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkSectionsToRender.class)
public abstract class MixinBedrockTerrainOitPixelLight {
    // Order-independent transparency draws translucent terrain through its own pipeline set.
    @ModifyExpressionValue(method = "renderOit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/oit/OitPipelineSet;getPipeline(Lnet/minecraft/client/renderer/oit/OitStage;)Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;"))
    private RenderPipeline nativePixelLight(final RenderPipeline pipeline) {
        return BedrockTerrainPipelines.select(pipeline);
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.frontend.FrontendRenderPipeline;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockShaderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPipelines;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderSystem.class)
public abstract class MixinNativeShaderCompilation {
    @WrapMethod(method = "getCompiledPipelineNullable")
    private static CompiledRenderPipeline viaFabricPlusBedrock$material(final RenderPipeline pipeline, final RenderPassLayout.Subpass subpass, final Operation<CompiledRenderPipeline> original) {
        // Wrap the complete method so this sees Iris's cached override, including cancelled returns.
        final CompiledRenderPipeline compiled = BedrockShaderPipelines.compiling(pipeline, () -> original.call(pipeline, subpass));
        if (compiled instanceof FrontendRenderPipeline frontend && frontend.backendRenderPipeline() instanceof IBedrockShaderPipeline material) {
            material.viaFabricPlusBedrock$material(BedrockShaderPipelines.alphaReference(pipeline), pipeline.getShaderDefines().flags().contains("MASKED_MULTITEXTURE"),
                    pipeline.getShaderDefines().flags().contains("PLAYER_NEAR_FADE"));
        }
        return compiled;
    }
}

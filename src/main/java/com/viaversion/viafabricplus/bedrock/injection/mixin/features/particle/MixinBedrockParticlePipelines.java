/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.particle;

import com.mojang.blaze3d.pipeline.PipelineCache;
import java.util.stream.Stream;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockParticleRenderTypes;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;


@Mixin(RenderPipelines.class)
public abstract class MixinBedrockParticlePipelines {
    @ModifyReturnValue(method = "staticPipelinesToPrecompile", at = @At("RETURN"))
    private static Stream<PipelineCache.Key> includeParticlePipelines(final Stream<PipelineCache.Key> pipelines) {
        return Stream.concat(pipelines, BedrockParticleRenderTypes.PIPELINES.stream().map(pipeline ->
                new PipelineCache.Key(pipeline, BedrockParticleRenderTypes.subpass(pipeline))));
    }
}

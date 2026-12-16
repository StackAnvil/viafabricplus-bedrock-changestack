/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import net.minecraft.client.renderer.RenderPassLayouts;
import com.mojang.blaze3d.pipeline.PipelineCache;
import java.util.stream.Stream;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorRenderTypes;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderEmission;
import java.util.ArrayList;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderPipelines.class)
public abstract class MixinBedrockActorPipelines {
    @ModifyReturnValue(method = "staticPipelinesToPrecompile", at = @At("RETURN"))
    private static Stream<PipelineCache.Key> includeActorPipelines(final Stream<PipelineCache.Key> pipelines) {
        final var result = new ArrayList<RenderPipeline>();
        result.addAll(BedrockActorRenderTypes.PIPELINES);
        result.addAll(BedrockShaderEmission.PIPELINES);
        return Stream.concat(pipelines, result.stream().map(pipeline ->
                new PipelineCache.Key(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0))));
    }
}

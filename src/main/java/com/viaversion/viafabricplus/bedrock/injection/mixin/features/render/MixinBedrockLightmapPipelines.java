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
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapRenderer;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainPipelines;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;

@Mixin(RenderPipelines.class)
public abstract class MixinBedrockLightmapPipelines {
    @ModifyReturnValue(method = "staticPipelinesToPrecompile", at = @At("RETURN"))
    private static Stream<PipelineCache.Key> includeNative(final Stream<PipelineCache.Key> pipelines) {
        final var result = new ArrayList<RenderPipeline>();
        result.addAll(BedrockTerrainPipelines.required());
        final var lightmap = new PipelineCache.Key(BedrockLightmapRenderer.PIPELINE, RenderPassLayouts.COLOR_ONLY.subpass(0));
        return Stream.concat(Stream.concat(pipelines, Stream.of(lightmap)), result.stream().map(pipeline ->
                new PipelineCache.Key(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0))));
    }
}

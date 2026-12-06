/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapRenderer;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainPipelines;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(RenderPipelines.class)
public abstract class MixinBedrockLightmapPipelines {
    @ModifyReturnValue(method = "requiredPipelines", at = @At("RETURN"))
    private static List<RenderPipeline> includeNative(final List<RenderPipeline> pipelines) {
        final var result = new ArrayList<>(pipelines);
        result.add(BedrockLightmapRenderer.PIPELINE);
        result.addAll(BedrockTerrainPipelines.required());
        return result;
    }
}

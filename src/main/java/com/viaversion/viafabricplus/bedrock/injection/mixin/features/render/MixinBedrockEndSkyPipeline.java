/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.fog.BedrockEndSkyPipeline;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderPipelines.class)
public abstract class MixinBedrockEndSkyPipeline {
    @ModifyReturnValue(method = "requiredPipelines", at = @At("RETURN"))
    private static List<RenderPipeline> includeNativeEndSky(final List<RenderPipeline> pipelines) {
        final var result = new ArrayList<>(pipelines);
        result.add(BedrockEndSkyPipeline.PIPELINE);
        return result;
    }
}

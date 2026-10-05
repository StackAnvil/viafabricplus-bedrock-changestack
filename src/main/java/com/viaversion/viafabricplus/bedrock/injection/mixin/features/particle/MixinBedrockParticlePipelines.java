/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.particle;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockParticleRenderTypes;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(RenderPipelines.class)
public abstract class MixinBedrockParticlePipelines {
    @ModifyReturnValue(method = "requiredPipelines", at = @At("RETURN"))
    private static List<RenderPipeline> includeParticlePipelines(final List<RenderPipeline> pipelines) {
        final var result = new ArrayList<>(pipelines);
        result.addAll(BedrockParticleRenderTypes.PIPELINES);
        return result;
    }
}

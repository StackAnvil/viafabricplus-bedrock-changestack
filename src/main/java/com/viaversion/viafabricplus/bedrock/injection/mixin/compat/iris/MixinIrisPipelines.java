/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Let Iris select the matching world, hand and shadow programs for native vertex buffers. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisPipelines", remap = false)
public abstract class MixinIrisPipelines {
    // Iris repeats the lookup with an explicit phase when the world pass binds the draw.
    @ModifyVariable(method = "getPipeline*", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static RenderPipeline viaFabricPlusBedrock$shaderEquivalent(final RenderPipeline pipeline) {
        return BedrockShaderPipelines.equivalent(pipeline);
    }
}

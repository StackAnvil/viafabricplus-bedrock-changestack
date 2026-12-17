/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderEmission;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPipelines;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisEmission;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pipeline.IrisPipelines;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import net.irisshaders.iris.shadows.ShadowRenderingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ShaderMap", remap = false)
public abstract class MixinIrisEmissionLookup {
    @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
    private void viaFabricPlusBedrock$bodyVertexStages(final ShaderKey key, final CallbackInfoReturnable<ExtendedShader> callback) {
        final var body = BedrockShaderEmission.bodyPipeline(BedrockShaderPipelines.compiling());
        if (body == null || ShadowRenderingState.areShadowsCurrentlyBeingRendered()
                || !(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline world)) return;
        final var bodyKey = IrisPipelines.getPipeline(world, body);
        if (bodyKey == null) return;
        final ExtendedShader program = ((BedrockIrisEmission) world).viaFabricPlusBedrock$emissionProgram(bodyKey, key);
        if (program != null) callback.setReturnValue(program);
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPipelines;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisGlint;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisGlintPrograms;
import net.irisshaders.iris.Iris;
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
public abstract class MixinIrisGlintLookup {
    @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
    private void viaFabricPlusBedrock$nativeGlint(final ShaderKey key, final CallbackInfoReturnable<ExtendedShader> callback) {
        final var pipeline = BedrockShaderPipelines.compiling();
        if (pipeline == null || !pipeline.getShaderDefines().flags().contains("GLINT")
                || ShadowRenderingState.areShadowsCurrentlyBeingRendered()
                || !(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline world)) return;
        callback.setReturnValue(((BedrockIrisGlintPrograms) world).viaFabricPlusBedrock$glintProgram(key, BedrockIrisGlint.lighting(pipeline)));
    }
}

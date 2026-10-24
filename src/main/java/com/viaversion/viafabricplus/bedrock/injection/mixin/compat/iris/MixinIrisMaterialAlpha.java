/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderAlpha;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisAlphaUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ExtendedShader", remap = false)
public abstract class MixinIrisMaterialAlpha {
    @Unique
    private BedrockIrisAlphaUniforms bedrock$sourceAlpha;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bedrock$locations(final CallbackInfo ci) {
        this.bedrock$sourceAlpha = new BedrockIrisAlphaUniforms(((GlProgram) (Object) this).getProgramId());
    }

    @Inject(method = "iris$setupState", at = @At("RETURN"))
    private void bedrock$bindSourceAlpha(final CallbackInfo ci) {
        this.bedrock$sourceAlpha.bind();
    }

    @ModifyExpressionValue(method = "iris$setupState", at = @At(value = "FIELD",
        target = "Lnet/irisshaders/iris/pipeline/programs/ExtendedShader;alphaTest:F"))
    private float bedrock$alphaReference(final float reference) {
        return BedrockShaderAlpha.reference(reference);
    }
}

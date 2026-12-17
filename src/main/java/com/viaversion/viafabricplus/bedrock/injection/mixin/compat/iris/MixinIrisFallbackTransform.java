/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisAlpha;
import net.irisshaders.iris.gl.blending.AlphaTest;
import net.irisshaders.iris.gl.state.ShaderAttributeInputs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.fallback.ShaderSynthesizer", remap = false)
public abstract class MixinIrisFallbackTransform {
    @ModifyReturnValue(method = "vsh", at = @At("RETURN"))
    private static String viaFabricPlusBedrock$vertex(final String source, @Local(argsOnly = true) final ShaderAttributeInputs inputs) {
        return inputs.hasTex() ? BedrockIrisAlpha.fallback(source, true) : source;
    }

    @ModifyReturnValue(method = "fsh", at = @At("RETURN"))
    private static String viaFabricPlusBedrock$fragment(final String source, @Local(argsOnly = true) final ShaderAttributeInputs inputs) {
        return inputs.hasTex() ? BedrockIrisAlpha.fallback(source, false) : source;
    }

    @WrapOperation(method = "fsh", at = @At(value = "INVOKE",
        target = "Lnet/irisshaders/iris/gl/blending/AlphaTest;toExpression(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"))
    private static String viaFabricPlusBedrock$javaAlpha(final AlphaTest test, final String alpha, final String reference,
                                           final String indent, final Operation<String> original,
                                           @Local(argsOnly = true) final ShaderAttributeInputs inputs) {
        final String expression = original.call(test, alpha, reference, indent);
        return inputs.hasTex() ? BedrockIrisAlpha.javaAlphaTest(expression) : expression;
    }
}

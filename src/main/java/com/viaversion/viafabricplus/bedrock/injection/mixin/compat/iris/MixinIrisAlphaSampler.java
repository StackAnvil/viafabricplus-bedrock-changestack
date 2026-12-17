/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisAlpha;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisSamplers;
import net.irisshaders.iris.gl.sampler.SamplerHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.samplers.IrisSamplers", remap = false)
public abstract class MixinIrisAlphaSampler {
    @WrapOperation(method = "addLevelSamplers", at = @At(value = "INVOKE",
        target = "Lnet/irisshaders/iris/gl/sampler/SamplerHolder;addExternalSampler(I[Ljava/lang/String;)V"))
    private static void viaFabricPlusBedrock$source(final SamplerHolder samplers, final int unit, final String[] names,
                                      final Operation<Void> original) {
        original.call(samplers, unit, names);
        if (unit == 0) {
            // Register separately: a gtexture override must not replace the native source as well.
            samplers.addExternalSampler(0, BedrockIrisAlpha.SAMPLER);
            BedrockIrisSamplers.EXTERNAL.forEach((name, external) -> {
                if (samplers.hasSampler(name)) samplers.addExternalSampler(external, name);
            });
        }
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import net.irisshaders.iris.uniforms.buffer.DrawUniforms;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisAlpha;
import net.irisshaders.iris.gl.uniform.UniformType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
public abstract class MixinIrisAlphaUniforms {
    @Inject(method = "addDrawUniforms", at = @At("RETURN"))
    private static void viaFabricPlusBedrock$register(final DrawUniforms uniforms, final CallbackInfo ci) {
        uniforms.externallyManagedUniform(BedrockIrisAlpha.ENABLED, UniformType.INT);
        uniforms.externallyManagedUniform(BedrockIrisAlpha.REFERENCE, UniformType.FLOAT);
    }
}

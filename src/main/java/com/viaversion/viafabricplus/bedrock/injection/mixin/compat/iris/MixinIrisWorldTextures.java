/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.mojang.renderpearl.util.TextureViewAndSampler;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisGlint;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisMaskedTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ExtendedShader", remap = false)
public abstract class MixinIrisWorldTextures {
    @Shadow private Map<String, Object> drawResources;

    @Inject(method = "texture", at = @At("HEAD"), cancellable = true)
    private void viaFabricPlusBedrock$worldTexture(final int unit, final CallbackInfoReturnable<TextureViewAndSampler> cir) {
        final String name = switch (unit) {
            case BedrockIrisMaskedTexture.UNIT -> BedrockIrisMaskedTexture.SAMPLER;
            case BedrockIrisGlint.UNIT -> BedrockIrisGlint.SAMPLER;
            case BedrockIrisMaskedTexture.PATTERN_UNIT -> BedrockIrisMaskedTexture.PATTERN_SAMPLER;
            default -> null;
        };
        // A shared shader may also draw a vanilla surface. Let Iris supply its fallback for absent textures.
        if (name != null) cir.setReturnValue(this.drawResources.get(name) instanceof TextureViewAndSampler texture ? texture : null);
    }
}

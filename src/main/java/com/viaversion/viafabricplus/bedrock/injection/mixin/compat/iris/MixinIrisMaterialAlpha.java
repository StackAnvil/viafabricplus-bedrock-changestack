/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import org.spongepowered.asm.mixin.Shadow;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisAlphaUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Both generated and pack shaders now bind through the RenderPearl GL pipeline.
@Mixin(GlRenderPipeline.class)
public abstract class MixinIrisMaterialAlpha {
    @Shadow public abstract GlProgram program();
    @Unique private BedrockIrisAlphaUniforms viaFabricPlusBedrock$sourceAlpha;

    @Inject(method = "bind", at = @At("RETURN"))
    private void viaFabricPlusBedrock$bindSourceAlpha(final CallbackInfo ci) {
        if (this.viaFabricPlusBedrock$sourceAlpha == null) {
            this.viaFabricPlusBedrock$sourceAlpha = new BedrockIrisAlphaUniforms(this.program().getProgramId());
        }
        this.viaFabricPlusBedrock$sourceAlpha.bind();
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockShaderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderAlpha;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GlRenderPipeline.class)
public abstract class MixinNativeShaderBinding implements IBedrockShaderPipeline {
    @Unique
    private float bedrock$alphaReference = Float.NaN;

    @Unique
    private boolean bedrock$masked;

    @Override
    public void bedrock$material(final float reference, final boolean masked) {
        this.bedrock$alphaReference = reference;
        this.bedrock$masked = masked;
    }

    @WrapMethod(method = "bind")
    private void bedrock$material(final Operation<Void> original) {
        BedrockShaderAlpha.bind(this.bedrock$alphaReference, this.bedrock$masked, () -> original.call());
    }
}

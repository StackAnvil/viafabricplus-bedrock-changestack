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
    private float viaFabricPlusBedrock$alphaReference = Float.NaN;

    @Unique
    private boolean viaFabricPlusBedrock$masked;

    @Unique
    private boolean viaFabricPlusBedrock$playerFade;

    @Override
    public void viaFabricPlusBedrock$material(final float reference, final boolean masked, final boolean playerFade) {
        this.viaFabricPlusBedrock$alphaReference = reference;
        this.viaFabricPlusBedrock$masked = masked;
        this.viaFabricPlusBedrock$playerFade = playerFade;
    }

    @WrapMethod(method = "bind")
    private void viaFabricPlusBedrock$material(final Operation<Void> original) {
        BedrockShaderAlpha.bind(this.viaFabricPlusBedrock$alphaReference, this.viaFabricPlusBedrock$masked, this.viaFabricPlusBedrock$playerFade, () -> original.call());
    }
}

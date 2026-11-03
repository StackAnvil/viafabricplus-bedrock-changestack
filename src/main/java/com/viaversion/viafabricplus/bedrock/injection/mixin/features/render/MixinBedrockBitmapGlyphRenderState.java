/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.renderpearl.api.textures.FilterMode;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockBitmapPipeline;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockTrueTypeFont;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GlyphRenderState.class)
public abstract class MixinBedrockBitmapGlyphRenderState {
    @Shadow @Final private TextRenderable renderable;

    @ModifyArg(method = "textureSetup", at = @At(value = "INVOKE", target =
            "Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"), index = 0)
    private FilterMode useNativeUnicodeSampling(final FilterMode original) {
        if (BedrockTrueTypeFont.usesNativeSampling(this.renderable)) return FilterMode.NEAREST;
        return BedrockBitmapPipeline.isSmoothed(this.renderable.guiPipeline()) ? FilterMode.LINEAR : original;
    }
}

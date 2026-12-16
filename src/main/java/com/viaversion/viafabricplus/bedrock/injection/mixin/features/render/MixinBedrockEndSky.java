/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockEndSkyTexture;
import com.viaversion.viafabricplus.bedrock.render.fog.BedrockEndSkyPipeline;
import com.viaversion.viafabricplus.bedrock.render.fog.BedrockFog;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.texture.TextureHandle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SkyRenderer.class)
public abstract class MixinBedrockEndSky {
    @ModifyArg(method = "renderEndSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"))
    private RenderPipeline nativeEndSky(final RenderPipeline original) {
        return BedrockFog.endSky() && BedrockEndSkyTexture.get() != null ? BedrockEndSkyPipeline.PIPELINE : original;
    }

    @ModifyExpressionValue(method = "renderEndSky", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SkyRenderer;endSkyTexture:Lnet/minecraft/client/renderer/texture/TextureHandle;"))
    private TextureHandle nativeEndTexture(final TextureHandle original) {
        if (!BedrockFog.endSky()) return original;
        final var texture = BedrockEndSkyTexture.get();
        return texture == null ? original : texture;
    }
}

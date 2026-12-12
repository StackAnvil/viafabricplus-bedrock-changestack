/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The classic Bedrock End sky draws no flash quad. The flash only brightens the lightmap.
 */
@Mixin(SkyRenderer.class)
public abstract class MixinBedrockEndFlashSky {
    @Inject(method = "renderEndFlash", at = @At("HEAD"), cancellable = true)
    private void noNativeFlashQuad(final RenderPass renderPass, final PoseStack poseStack, final float intensity, final float xAngle, final float yAngle, final CallbackInfo ci) {
        if (BedrockLightmapExtractor.lightingDimension(Minecraft.getInstance()) == Dimension.END) ci.cancel();
    }
}

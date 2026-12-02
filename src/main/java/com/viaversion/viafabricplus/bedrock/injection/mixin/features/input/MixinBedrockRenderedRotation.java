/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.viaversion.viafabricplus.bedrock.input.BedrockRenderedRotation;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class MixinBedrockRenderedRotation {
    @Inject(method = "alignWithEntity", at = @At("HEAD"))
    private void recordRenderedRotation(final float partialTick, final CallbackInfo ci) {
        if ((Object) this == Minecraft.getInstance().gameRenderer.mainCamera()) {
            BedrockRenderedRotation.frame(partialTick);
        }
    }
}

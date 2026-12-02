/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.viaversion.viafabricplus.bedrock.camera.BedrockCameraPosition;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinBedrockDeathCameraEffects {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void retainNativeDeathOrientation(final CameraRenderState camera, final PoseStack poses, final CallbackInfo ci) {
        if (BedrockCameraPosition.defaultDeathActive()) ci.cancel();
    }

    /**
     * Java rolls the view up to 40 degrees while the camera's player dies. Native has no death roll: with a server free
     * camera set, a native 1.26.60.5 death keeps the same level view.
     */
    @WrapWithCondition(method = "bobHurt", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 0), require = 1, allow = 1)
    private boolean skipJavaDeathRoll(final PoseStack poses, final Axis axis, final float degrees) {
        return !BedrockInputPermissions.isBedrockConnection();
    }
}

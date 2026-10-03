/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class MixinBedrockFirstPersonProjection {
    @WrapOperation(method = "render3dHud", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"))
    private void nativeProjection(final Projection projection, final float near, final float far, final float fov,
                                  final float width, final float height, final Operation<Void> original,
                                  @Local(argsOnly = true) final CameraRenderState camera,
                                  @Local(argsOnly = true) final PlayerRenderState player) {
        final var nativeView = camera.isFirstPerson && !camera.isPanoramicMode
                ? BedrockPlayerSkins.firstPersonProjection(player.avatarRenderState, camera.fogType,
                    camera.cameraEntityPartialTicks) : null;
        // Projection retains Java's reversed depth convention and the active GPU depth range.
        original.call(projection, nativeView == null ? near : nativeView.nearPlane(), far,
                nativeView == null ? fov : nativeView.fieldOfView(), width, height);
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Retains native material coverage in ordinary inventory avatars and other GUI textures. */
@Mixin(PictureInPictureRenderer.class)
public abstract class MixinPictureInPictureRenderer {
    @WrapOperation(method = "prepare", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/render/pip/PictureInPictureRenderer;renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/PictureInPictureRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private void nativeMaterialCoverage(final PictureInPictureRenderer<?> renderer, final PictureInPictureRenderState state,
                                       final PoseStack poses, final SubmitNodeCollector collector, final Operation<Void> original) {
        BedrockGuiActorContext.picture(() -> {
            original.call(renderer, state, poses, collector);
            return null;
        });
    }
}

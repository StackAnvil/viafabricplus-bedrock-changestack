/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Retains native material coverage in ordinary inventory avatars and other GUI textures. */
@Mixin(PictureInPictureRenderer.class)
public abstract class MixinPictureInPictureRenderer {
    @ModifyArg(method = "blitTexture", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/state/gui/BlitRenderState;<init>(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/client/gui/render/TextureSetup;Lorg/joml/Matrix3x2fc;IIIIFFFFILnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)V"), index = 11)
    private int nativePortraitOpacity(final int color, @Local(argsOnly = true) final PictureInPictureRenderState state) {
        if (!(state instanceof GuiEntityRenderState entity)) return color;
        final var context = BedrockGuiActorContext.frame(entity.renderState());
        return context == null ? color : context.compositeColor(color);
    }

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

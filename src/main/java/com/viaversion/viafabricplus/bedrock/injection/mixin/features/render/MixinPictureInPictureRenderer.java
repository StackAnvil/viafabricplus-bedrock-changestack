/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeStructurePreview;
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
            "Lnet/minecraft/client/renderer/state/gui/BlitRenderState;<init>(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/client/gui/render/TextureSetup;Lorg/joml/Matrix3x2fc;IIIIFFFFILnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)V"), index = 11)
    private int nativePortraitOpacity(final int color, @Local(argsOnly = true) final PictureInPictureRenderState state) {
        if (!(state instanceof GuiEntityRenderState entity)) return color;
        if (entity.renderState() instanceof NativeStructurePreview.Frame frame)
            return (color & 0xFFFFFF) | (Math.round((color >>> 24) * frame.alpha) << 24);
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

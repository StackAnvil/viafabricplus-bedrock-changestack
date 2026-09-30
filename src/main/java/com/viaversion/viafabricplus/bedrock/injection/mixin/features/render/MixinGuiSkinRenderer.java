/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.gui.render.pip.GuiSkinRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiSkinRenderer.class)
public abstract class MixinGuiSkinRenderer {
    @WrapOperation(method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiSkinRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/Identifier;III)V"))
    private <S> void bedrockPreviewSurfaces(final SubmitNodeCollector collector, final Model<S> model,
                                          final S state, final PoseStack pose, final Identifier texture,
                                          final int light, final int overlay, final int tint,
                                          final Operation<Void> original) {
        original.call(collector, model, state, pose, texture, light, overlay, tint);
        for (final var surface : BedrockPlayerSkins.previewSurfaces(texture))
            original.call(collector, surface.model(), Unit.INSTANCE, pose, surface.texture(), light, overlay, tint);
    }
}

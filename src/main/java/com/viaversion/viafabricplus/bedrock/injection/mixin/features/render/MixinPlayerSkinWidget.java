/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.model.Model;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerSkinWidget.class)
public abstract class MixinPlayerSkinWidget {
    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;skin(Lnet/minecraft/client/model/Model$Simple;Lnet/minecraft/resources/Identifier;FFFFIIII)V"))
    private void bedrockPreviewModel(final GuiGraphicsExtractor graphics, final Model.Simple model,
                                    final Identifier texture, final float scale, final float rotationX,
                                    final float rotationY, final float pivotY, final int left, final int top,
                                    final int right, final int bottom, final Operation<Void> original) {
        final Model.Simple custom = BedrockPlayerSkins.previewModel(texture);
        original.call(graphics, custom == null ? model : custom, texture, scale, rotationX, rotationY, pivotY, left, top, right, bottom);
    }
}

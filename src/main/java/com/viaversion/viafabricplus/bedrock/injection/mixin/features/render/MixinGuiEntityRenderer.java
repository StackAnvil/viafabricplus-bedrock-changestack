/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;

/** Corrects only native GUI actor frames inside Minecraft's ordinary entity submission. */
@Mixin(GuiEntityRenderer.class)
public abstract class MixinGuiEntityRenderer {
    @WrapMethod(method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V")
    private void nativePerspective(final GuiEntityRenderState state, final PoseStack pose,
                                   final SubmitNodeCollector collector, final Operation<Void> original) {
        final var context = BedrockGuiActorContext.frame(state.renderState());
        if (context == null) { original.call(state, pose, collector); return; }
        pose.pushPose();
        try {
            // PIP starts with (width,width,-width); native uses (width,-width,1).
            BedrockGuiActorContext.correctPose(pose, state.scale(), net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
            context.scoped(() -> { original.call(state, pose, collector); return null; });
        } finally {
            pose.popPose();
        }
    }
}

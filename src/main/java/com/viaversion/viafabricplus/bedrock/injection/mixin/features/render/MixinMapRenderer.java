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
import com.viaversion.viafabricplus.bedrock.appearance.BedrockMapIcons;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockMapDecorationIcon;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapRenderer.class)
public abstract class MixinMapRenderer {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void useNativeDecorationIcons(final MapId id, final MapItemSavedData data, final MapRenderState state, final CallbackInfo ci) {
        final int count = state.decorations.size();
        for (int index = 0; index < count; index++) {
            ((IBedrockMapDecorationIcon) state.decorations.get(index))
                .viaFabricPlusBedrock$setIcon(BedrockMapIcons.icon(id.id(), index, count));
        }
    }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"))
    private void drawNativeDecorationIcon(final SubmitNodeCollector collector, final PoseStack poseStack, final RenderType type,
                                          final SubmitNodeCollector.CustomGeometryRenderer renderer, final Operation<Void> original,
                                          @Local(argsOnly = true) final MapRenderState state, @Local(argsOnly = true) final int light,
                                          @Local final MapRenderState.MapDecorationRenderState decoration) {
        final BedrockMapIcons.Icon icon = ((IBedrockMapDecorationIcon) decoration).viaFabricPlusBedrock$icon();
        if (icon == null) {
            original.call(collector, poseStack, type, renderer);
            return;
        }
        // The Java decoration quad and depth step, with the native icon multiplied by its color.
        final float depth = state.decorations.indexOf(decoration) * -0.001F;
        original.call(collector, poseStack, RenderTypes.text(icon.texture()), (SubmitNodeCollector.CustomGeometryRenderer) (pose, consumer) -> {
            consumer.addVertex(pose, -1, 1, depth).setColor(icon.argb()).setUv(icon.u0(), icon.v0()).setLight(light);
            consumer.addVertex(pose, 1, 1, depth).setColor(icon.argb()).setUv(icon.u1(), icon.v0()).setLight(light);
            consumer.addVertex(pose, 1, -1, depth).setColor(icon.argb()).setUv(icon.u1(), icon.v1()).setLight(light);
            consumer.addVertex(pose, -1, -1, depth).setColor(icon.argb()).setUv(icon.u0(), icon.v1()).setLight(light);
        });
    }

}

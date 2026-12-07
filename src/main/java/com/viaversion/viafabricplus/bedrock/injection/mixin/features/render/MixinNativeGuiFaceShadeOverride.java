/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemShading;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws the quads of a block-shaded GUI item with their shade direction override as the normal, so a face that native
 * draws without a face shade gets the up shade; see {@link NativeInventoryItemShading#faceShadeOverrides}.
 */
@Mixin(ItemFeatureRenderer.class)
public abstract class MixinNativeGuiFaceShadeOverride {
    @WrapOperation(method = "prepareMainSubmit", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBakedQuad(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/resources/model/geometry/BakedQuad;Lcom/mojang/blaze3d/vertex/QuadInstance;)V"))
    private void shadeLikeOverride(final VertexConsumer consumer, final PoseStack.Pose pose, final BakedQuad quad, final QuadInstance instance,
                                   final Operation<Void> original) {
        original.call(consumer, pose, withShadeDirection(quad), instance);
    }

    @WrapOperation(method = "prepareMainSubmit", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBakedQuadWithGlint(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/resources/model/geometry/BakedQuad;Lcom/mojang/blaze3d/vertex/QuadInstance;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;)V"))
    private void shadeGlintLikeOverride(final VertexConsumer consumer, final PoseStack.Pose pose, final BakedQuad quad, final QuadInstance instance,
                                        final PoseStack.Pose glintPose, final Operation<Void> original) {
        original.call(consumer, pose, withShadeDirection(quad), instance, glintPose);
    }

    private static BakedQuad withShadeDirection(final BakedQuad quad) {
        final var override = quad.materialInfo().shadeDirectionOverride();
        if (override == null || override == quad.direction() || !NativeInventoryItemShading.faceShadeOverrides()) return quad;
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), quad.packedUV0(), quad.packedUV1(),
                quad.packedUV2(), quad.packedUV3(), override, quad.materialInfo());
    }
}

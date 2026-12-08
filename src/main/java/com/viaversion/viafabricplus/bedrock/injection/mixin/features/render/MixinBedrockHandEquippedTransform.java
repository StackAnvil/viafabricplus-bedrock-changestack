/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockHandEquippedItem;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The native hand-equipped transform replaces the item model's third-person display transform. */
@Mixin(ItemStackRenderState.LayerRenderState.class)
public abstract class MixinBedrockHandEquippedTransform {
    @WrapOperation(method = "applyTransform", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/resources/model/cuboid/ItemTransform;apply(ZLcom/mojang/blaze3d/vertex/PoseStack$Pose;)V"),
        require = 1)
    private void nativeHandEquippedTransform(final ItemTransform transform, final boolean leftHand, final PoseStack.Pose pose,
                                             final Operation<Void> original) {
        if (BedrockHandEquippedItem.placing()) ItemTransform.NO_TRANSFORM.apply(leftHand, pose);
        else original.call(transform, leftHand, pose);
    }
}

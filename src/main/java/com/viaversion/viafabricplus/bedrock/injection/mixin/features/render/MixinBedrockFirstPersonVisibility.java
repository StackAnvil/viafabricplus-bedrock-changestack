/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class MixinBedrockFirstPersonVisibility {
    @WrapMethod(method = "submitHandsWithItems")
    private void nativeVisibility(final float partialTick, final PoseStack poses, final SubmitNodeCollector collector,
                                  final PlayerRenderState player, final FirstPersonHandsAndItemsRenderState items,
                                  final Operation<Void> original) {
        BedrockPlayerSkins.submitFirstPerson(partialTick, player.avatarRenderState, items,
                () -> original.call(partialTick, poses, collector, player, items));
    }

    @WrapOperation(method = "submitHandsWithItems", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 0))
    private void nativePitch(final PoseStack poses, final Axis axis, final float angle, final Operation<Void> original) {
        original.call(poses, axis, BedrockPlayerSkins.firstPersonRotation(true, angle));
    }

    @WrapOperation(method = "submitHandsWithItems", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 1))
    private void nativeYaw(final PoseStack poses, final Axis axis, final float angle, final Operation<Void> original) {
        original.call(poses, axis, BedrockPlayerSkins.firstPersonRotation(false, angle));
    }

    @Inject(method = "submitHandsWithItems", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 1,
            shift = At.Shift.AFTER))
    private void nativeActor(final float partialTick, final PoseStack poses, final SubmitNodeCollector collector,
                             final PlayerRenderState player, final FirstPersonHandsAndItemsRenderState items,
                             final CallbackInfo callback) {
        BedrockPlayerSkins.submitFirstPersonActor(poses, collector, player.avatarRenderState.lightCoords);
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void nativeItem(final PlayerRenderState player, final FirstPersonHandsAndItemsRenderState items,
                            final float partialTick, final float pitch, final InteractionHand hand,
                            final float swing, final ItemStack stack, final float height,
                            final PoseStack poses, final SubmitNodeCollector collector, final int light, final CallbackInfo callback) {
        if (BedrockPlayerSkins.firstPersonItemSubmitted(hand)) callback.cancel();
    }

    @Inject(method = "submitPlayerHand", at = @At("HEAD"), cancellable = true)
    private void nativeHand(final CallbackInfo callback) {
        if (BedrockPlayerSkins.firstPersonActorSubmitted()) callback.cancel();
    }
}

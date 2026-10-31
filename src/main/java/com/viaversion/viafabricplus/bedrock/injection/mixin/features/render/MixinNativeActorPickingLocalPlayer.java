/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPicking;
import com.viaversion.viafabricplus.bedrock.render.NativeActorAttackPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(LocalPlayer.class)
public abstract class MixinNativeActorPickingLocalPlayer {
    @ModifyExpressionValue(method = "raycastHitResult", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
    private Predicate<Entity> nativeAttackRangeTargets(final Predicate<Entity> original, final float partialTick, final Entity camera) {
        final Vec3 start = camera.getEyePosition(partialTick);
        final double reach = ((LocalPlayer) (Object) this).entityInteractionRange();
        return BedrockActorPicking.filter(original, camera, start, start.add(camera.getHeadLookAngle().scale(reach)));
    }

    @ModifyExpressionValue(method = "pick", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
    private static Predicate<Entity> nativeInteractionTargets(final Predicate<Entity> original, final Entity camera,
                                                             final double blockReach, final double entityReach, final float partialTick) {
        final Vec3 start = camera.getEyePosition(partialTick);
        return BedrockActorPicking.filter(original, camera, start, start.add(camera.getViewVector(partialTick).scale(entityReach)));
    }

    @Inject(method = "filterHitResult", at = @At("HEAD"), cancellable = true)
    private static void nativeBlockCenterRange(final HitResult hit, final Vec3 eye, final double reach,
                                               final CallbackInfoReturnable<HitResult> cir) {
        final Entity camera = Minecraft.getInstance().getCameraEntity();
        if (camera != null && BedrockActorPicking.nativeCamera(camera)
                && ClientPlayNetworking.canSend(NativeActorAttackPayload.TYPE)
                && hit instanceof BlockHitResult && hit.getType() == HitResult.Type.BLOCK) {
            cir.setReturnValue(BedrockActorPicking.filterBlockHit(hit, eye, reach));
        }
    }

}

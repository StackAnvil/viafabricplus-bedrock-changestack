/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockRiderRotation;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import com.viaversion.viafabricplus.bedrock.render.BedrockSeatCameraRelax;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorDataIds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A seated rider's SEAT_THIRD_PERSON_CAMERA_RADIUS replaces the third-person camera distance, as the native orbit camera
 * (0x146f31d20) uses the seat's radius override instead of its own radius. The distance left after collisions then follows
 * the native avoidance spring, which only a seat's SEAT_CAMERA_RELAX_DISTANCE_SMOOTHING makes visible.
 */
@Mixin(Camera.class)
public abstract class MixinSeatCameraRadius {
    @Shadow
    private Entity entity;

    @Unique
    private BedrockSeatCameraRelax.State viaFabricPlusBedrock$seatCamera;

    @Unique
    private long viaFabricPlusBedrock$seatCameraFrame;

    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float seatCameraDistance(final Camera camera, final float distance, final Operation<Float> original) {
        if (!(this.entity instanceof LocalPlayer player) || !BedrockInputPermissions.isBedrockConnection()) {
            this.viaFabricPlusBedrock$seatCamera = null;
            return original.call(camera, distance);
        }
        final var actor = player.getVehicle() == null ? null : BedrockActorState.state(player.getUUID());
        final Map<ActorDataIds, Number> data = actor == null ? null : actor.numericMetadata();
        final float radius = BedrockRiderRotation.cameraRadius(data);
        final float constrained = original.call(camera, radius > 0F ? radius : distance);
        final long now = System.nanoTime();
        final float delta = this.viaFabricPlusBedrock$seatCamera == null ? 0F : Math.max(0F, (now - this.viaFabricPlusBedrock$seatCameraFrame) / 1_000_000_000F);
        this.viaFabricPlusBedrock$seatCameraFrame = now;
        this.viaFabricPlusBedrock$seatCamera = BedrockSeatCameraRelax.step(this.viaFabricPlusBedrock$seatCamera, constrained,
                BedrockRiderRotation.cameraRelaxSpring(data), delta);
        return this.viaFabricPlusBedrock$seatCamera.distance();
    }
}

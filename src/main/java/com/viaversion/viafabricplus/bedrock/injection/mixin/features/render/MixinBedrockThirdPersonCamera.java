/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.camera.BedrockThirdPersonCamera;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockRiderRotation;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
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
 * Replaces Java's third-person camera collision with the native camera avoidance of the vanilla third-person presets.
 * A seated rider's SEAT_THIRD_PERSON_CAMERA_RADIUS replaces the orbit radius, as the native orbit camera (0x146f31d20) uses
 * the seat's radius override. Its SEAT_CAMERA_RELAX_DISTANCE_SMOOTHING replaces the avoidance spring.
 */
@Mixin(Camera.class)
public abstract class MixinBedrockThirdPersonCamera {
    @Shadow
    private Entity entity;

    @Unique
    private BedrockThirdPersonCamera viaFabricPlusBedrock$thirdPerson;

    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float nativeCameraAvoidance(final Camera camera, final float distance, final Operation<Float> original) {
        if (!(this.entity instanceof LocalPlayer player) || !BedrockInputPermissions.isBedrockConnection()) {
            this.viaFabricPlusBedrock$thirdPerson = null;
            return original.call(camera, distance);
        }
        if (this.viaFabricPlusBedrock$thirdPerson == null) {
            this.viaFabricPlusBedrock$thirdPerson = new BedrockThirdPersonCamera();
        }
        final var actor = player.getVehicle() == null ? null : BedrockActorState.state(player.getUUID());
        final Map<ActorDataIds, Number> data = actor == null ? null : actor.numericMetadata();
        final float radius = BedrockRiderRotation.cameraRadius(data);
        return this.viaFabricPlusBedrock$thirdPerson.distance(camera, radius > 0F ? radius : distance,
                BedrockRiderRotation.cameraRelaxSpring(data));
    }
}

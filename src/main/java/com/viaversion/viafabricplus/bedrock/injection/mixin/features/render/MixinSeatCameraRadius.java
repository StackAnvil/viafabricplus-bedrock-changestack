/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockRiderRotation;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A seated rider's SEAT_THIRD_PERSON_CAMERA_RADIUS replaces the third-person camera distance, as the native orbit camera
 * (0x146f31d20) uses the seat's radius override instead of its own radius.
 */
@Mixin(Camera.class)
public abstract class MixinSeatCameraRadius {
    @Shadow
    private Entity entity;

    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float seatCameraRadius(final float distance) {
        if (!(this.entity instanceof LocalPlayer player) || player.getVehicle() == null || !BedrockInputPermissions.isBedrockConnection()) {
            return distance;
        }
        final var actor = BedrockActorState.state(player.getUUID());
        final float radius = actor == null ? 0F : BedrockRiderRotation.cameraRadius(actor.numericMetadata());
        return radius > 0F ? radius : distance;
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Rider rotation for actor flag 126, ROTATION_LOCKED_TO_VEHICLE. */
public final class BedrockRiderRotation {

    private BedrockRiderRotation() {
    }

    /**
     * Native MobPassengerRotationSystem (0x14ad6d110) copies the vehicle's yaw to the rider each tick.
     * It also copies the body yaw, but only from a vehicle that has one, so a boat leaves the rider's body yaw alone.
     */
    public static void lockToVehicle(final LivingEntity rider, final Entity vehicle) {
        rider.setYRot(vehicle.getYRot());
        if (vehicle instanceof LivingEntity mob) {
            rider.setYBodyRot(mob.yBodyRot);
        }
    }

}

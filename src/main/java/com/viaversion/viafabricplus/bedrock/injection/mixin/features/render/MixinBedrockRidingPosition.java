/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.render.BedrockRidingAnchors;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class MixinBedrockRidingPosition {
    @WrapOperation(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPassengerRidingPosition(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 nativePassengerAnchor(final Entity vehicle, final Entity passenger, final Operation<Vec3> original) {
        final var connection = ViaFabricPlus.api().userConnection();
        if (connection != null) {
            final Vec3 position = BedrockRidingAnchors.ridingPosition(connection,
                    passenger.getId(), passenger.getUUID(), vehicle.getUUID(), vehicle.position(), vehicle.getYRot(),
                    passenger.getVehicleAttachmentPoint(vehicle));
            if (position != null) return position;
        }
        return original.call(vehicle, passenger);
    }
}

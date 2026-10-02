/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.render.BedrockRidingAnchors;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class MixinBedrockRidingPosition {
    @Inject(method = "getPassengerRidingPosition", at = @At("HEAD"), cancellable = true)
    private void nativePassengerAnchor(final Entity passenger, final CallbackInfoReturnable<Vec3> cir) {
        final Entity vehicle = (Entity) (Object) this;
        final Vec3 position = BedrockRidingAnchors.ridingPosition(ViaFabricPlus.api().userConnection(),
                passenger.getId(), passenger.getUUID(), vehicle.getUUID(), vehicle.position(), vehicle.getYRot(),
                passenger.getVehicleAttachmentPoint(vehicle));
        if (position != null) cir.setReturnValue(position);
    }
}

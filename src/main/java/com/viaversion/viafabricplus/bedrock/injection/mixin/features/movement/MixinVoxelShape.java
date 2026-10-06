/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.BedrockCollisionContacts;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VoxelShape.class)
public abstract class MixinVoxelShape {

    @Inject(method = "collide", at = @At("HEAD"), cancellable = true)
    private void nativeContactClipping(final Direction.Axis axis, final AABB box, final double distance, final CallbackInfoReturnable<Double> cir) {
        if (BedrockInputPermissions.isBedrockConnection()) {
            cir.setReturnValue(BedrockCollisionContacts.collide((VoxelShape) (Object) this, axis, box, distance));
        }
    }

}

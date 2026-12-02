/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Java turns a new horse, llama or camel rider to the vehicle's rotation. A native Bedrock rider keeps its own yaw and
 * pitch when it mounts, so the seat lock and actor flag 126 are the only rules that turn it.
 */
@Mixin(AbstractHorse.class)
public abstract class MixinAbstractHorseRider {
    @WrapWithCondition(method = "addPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;absSnapRotationTo(FF)V"))
    private boolean keepTheRiderRotation(final Entity passenger, final float yaw, final float pitch) {
        return !BedrockInputPermissions.isBedrockConnection();
    }
}

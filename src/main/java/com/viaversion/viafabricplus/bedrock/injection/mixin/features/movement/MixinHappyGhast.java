/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalCollisions;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HappyGhast.class)
public abstract class MixinHappyGhast {

    /** Keep a ghast that rose under the standing local player solid, so the native move can carry the player up. */
    @ModifyReturnValue(method = "canBeCollidedWith", at = @At("RETURN"))
    private boolean carryTheStandingPlayer(final boolean collides, final Entity entity) {
        final HappyGhast ghast = (HappyGhast) (Object) this;
        if (collides || !(entity instanceof LocalPlayer) || ghast.isBaby() || !ghast.isAlive()
                || !BedrockInputPermissions.isBedrockConnection()) {
            return collides;
        }
        return entity.getY() >= ghast.getBoundingBox().maxY - PhysicalCollisions.PLATFORM_LIFT;
    }

}

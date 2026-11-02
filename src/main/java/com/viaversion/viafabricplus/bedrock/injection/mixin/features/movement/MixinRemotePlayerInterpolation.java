/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.viaversion.viafabricplus.bedrock.movement.RemotePlayerInterpolationHandler;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class MixinRemotePlayerInterpolation {
    @ModifyReturnValue(method = "createInterpolationHandler", at = @At("RETURN"))
    private InterpolationHandler decorateRemotePlayerInterpolation(final InterpolationHandler host) {
        return (Object) this instanceof RemotePlayer player ? new RemotePlayerInterpolationHandler(player, host) : host;
    }
}

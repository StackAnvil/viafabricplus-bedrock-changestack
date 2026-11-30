/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockRiderRotation;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The native camera clamps the seat lock every frame, so mouse turns between ticks stay inside the limit. */
@Mixin(Entity.class)
public abstract class MixinEntityRiderTurn {
    @Inject(method = "turn", at = @At("RETURN"))
    private void clampToSeatLock(final double xo, final double yo, final CallbackInfo ci) {
        if (!((Object) this instanceof LocalPlayer player) || player.getVehicle() == null || !BedrockInputPermissions.isBedrockConnection()) {
            return;
        }
        final var actor = BedrockActorState.state(player.getUUID());
        BedrockRiderRotation.applySeatLock(player, player.getVehicle(), actor == null ? null : BedrockRiderRotation.seatLock(actor.numericMetadata()), false);
    }
}

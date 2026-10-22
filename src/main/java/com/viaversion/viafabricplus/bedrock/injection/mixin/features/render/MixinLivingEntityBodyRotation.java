/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerBodyRotation;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityBodyRotation {
    @Inject(method = "tickHeadTurn", at = @At("HEAD"), cancellable = true)
    private void nativePlayerBodyRotation(final float javaTarget, final CallbackInfo ci) {
        if ((Object) this instanceof RemotePlayer player && BedrockActorState.state(player.getUUID()) != null) {
            player.yBodyRot = BedrockPlayerBodyRotation.tick(player.yBodyRot, player.getYRot(),
                    (float) player.getX() - (float) player.xo, (float) player.getZ() - (float) player.zo,
                    player.getSwingAnimation(1F) > 0F, player.isPassenger());
            ci.cancel();
        }
    }
}

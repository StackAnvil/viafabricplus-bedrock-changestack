/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.movement.RemotePlayerInterpolationHandler;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerBodyRotation;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityBodyRotation {
    @Unique
    private BedrockPlayerBodyRotation nativeBodyRotation;

    @Inject(method = "tickHeadTurn", at = @At("HEAD"), cancellable = true)
    private void nativePlayerBodyRotation(final float javaTarget, final CallbackInfo ci) {
        if (!((Object) this instanceof RemotePlayer player)) return;
        if (this.nativeBodyRotation == null) this.nativeBodyRotation = new BedrockPlayerBodyRotation();
        final boolean nativeActor = BedrockActorState.state(player.getUUID()) != null;
        final float body = this.nativeBodyRotation.beginTick(nativeActor, player.yBodyRot);
        if (nativeActor) {
            final var interpolation = player.getInterpolation() instanceof RemotePlayerInterpolationHandler handler ? handler : null;
            final var displacement = interpolation == null ? null : interpolation.bodyDisplacement();
            if (body != player.yBodyRot) player.yBodyRotO = body;
            player.yBodyRot = BedrockPlayerBodyRotation.tick(body, player.getYRot(),
                    displacement == null ? (float) player.getX() - (float) player.xo : displacement.x(),
                    displacement == null ? (float) player.getZ() - (float) player.zo : displacement.z(),
                    player.getSwingAnimation(1F) > 0F, player.isPassenger());
            if (interpolation != null) interpolation.finishBodyTick();
            ci.cancel();
        }
    }
}

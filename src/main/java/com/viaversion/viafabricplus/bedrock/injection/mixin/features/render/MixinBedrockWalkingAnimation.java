/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockWalkingAnimation;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractClientPlayer.class)
public abstract class MixinBedrockWalkingAnimation implements BedrockWalkingAnimation.Provider {
    @Unique
    private final BedrockWalkingAnimation bedrockWalkingAnimation = new BedrockWalkingAnimation();

    @Override
    public BedrockWalkingAnimation bedrockWalkingAnimation() {
        return this.bedrockWalkingAnimation;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void walkingDistance(final CallbackInfo ci) {
        final AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        this.bedrockWalkingAnimation.tick((float) player.getX() - (float) player.xo,
                (float) player.getZ() - (float) player.zo);
        final var velocity = player.getDeltaMovement();
        this.bedrockWalkingAnimation.tickView((float) velocity.x, (float) velocity.y, (float) velocity.z,
                player.onGround(), player.isSwimming(), player.isAlive(), player.isPassenger());
    }
}

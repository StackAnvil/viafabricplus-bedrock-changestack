/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockWalkingAnimation;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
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
        if (!BedrockRenderingMetadata.bedrockSession()) return;
        final AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        this.bedrockWalkingAnimation.tick((float) player.getX() - (float) player.xo,
                (float) player.getZ() - (float) player.zo);
        final var velocity = player.getDeltaMovement();
        this.bedrockWalkingAnimation.tickView((float) velocity.x, (float) velocity.y, (float) velocity.z,
                player.onGround(), player.isSwimming(), player.isAlive(), player.isPassenger());
    }
}

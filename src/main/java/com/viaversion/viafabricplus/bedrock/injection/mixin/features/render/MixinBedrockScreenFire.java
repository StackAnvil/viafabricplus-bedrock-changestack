/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The 1.26.60.5 client draws no screen fire while its player has fire resistance. Paired frames on fire blocks and in lava
 * show the overlay without the effect and none with it, while Java draws it whenever the player burns.
 */
@Mixin(LevelExtractor.class)
public abstract class MixinBedrockScreenFire {
    @ModifyExpressionValue(method = "extractPlayerState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"), require = 1)
    private boolean hideFireUnderFireResistance(final boolean onFire) {
        final var minecraft = Minecraft.getInstance();
        return onFire && !(BedrockLightmapExtractor.dimension(minecraft) != null && minecraft.player != null
            && minecraft.player.hasEffect(MobEffects.FIRE_RESISTANCE));
    }
}

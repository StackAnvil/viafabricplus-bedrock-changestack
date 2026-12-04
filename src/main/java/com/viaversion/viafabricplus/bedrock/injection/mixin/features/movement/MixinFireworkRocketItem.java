/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockMovementEffects;
import com.viaversion.viafabricplus.bedrock.input.BedrockPhysicalReplay;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireworkRocketItem.class)
public abstract class MixinFireworkRocketItem {

    @Inject(method = "use", at = @At("HEAD"))
    private void predictLocalGlideBoost(final Level level, final Player player, final InteractionHand hand, final CallbackInfoReturnable<InteractionResult> cir) {
        if (player instanceof LocalPlayer local && player.isFallFlying() && BedrockInputPermissions.isBedrockConnection()) {
            // Java uses the item before the physics of the input that precedes the server's use tick. Native boosts
            // from the next input on, before the server confirms the rocket, and history replay repeats the admission.
            BedrockPhysicalReplay.nextWorldPhysics(local, () -> BedrockMovementEffects.predictGlideBoost(local.getId()));
        }
    }

}

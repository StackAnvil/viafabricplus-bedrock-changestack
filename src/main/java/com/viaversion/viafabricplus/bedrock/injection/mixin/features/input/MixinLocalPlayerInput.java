/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.raphimc.viabedrock.api.model.PlayerInputPermissions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class MixinLocalPlayerInput {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isShiftKeyDown()Z", ordinal = 0))
    private boolean predictSneakPress(final LocalPlayer player, final Operation<Boolean> original) {
        if (!BedrockInputPermissions.active() || !(player.input instanceof KeyboardInput)) {
            return original.call(player);
        }
        // Java determines crouching before KeyboardInput.tick refreshes keyPresses.
        // BDS applies a sneak press immediately and retains the slow release step.
        return BedrockInputPermissions.current().allows(PlayerInputPermissions.Control.SNEAK)
            && (original.call(player) || Minecraft.getInstance().options.keyShift.isDown());
    }
}

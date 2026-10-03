/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class MixinKeyboardInput extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void applyPermissions(final CallbackInfo ci) {
        BedrockInputPermissions.capture(this.keyPresses);
        final var player = Minecraft.getInstance().player;
        this.keyPresses = BedrockInputPermissions.filter(this.keyPresses, player != null && player.isPassenger());
        this.moveVector = BedrockInputPermissions.movement(this.keyPresses);
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.player.ClientInput;
import net.raphimc.viabedrock.api.model.PlayerInputPermissions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientInput.class)
public abstract class MixinClientInput {
    @Inject(method = "makeJump", at = @At("HEAD"), cancellable = true)
    private void applyJumpPermission(final CallbackInfo ci) {
        if (!BedrockInputPermissions.current().allows(PlayerInputPermissions.Control.JUMP)) {
            ci.cancel();
        }
    }
}

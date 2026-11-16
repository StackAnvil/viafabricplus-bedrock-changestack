/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.chat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Bedrock has no chat signing, so the Java notice about unverifiable chat does not apply to Bedrock servers. */
@Mixin(ClientPacketListener.class)
public abstract class MixinInsecureChatToast {

    @WrapOperation(method = "handleLogin", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V"),
            require = 1, allow = 1)
    private void hideInsecureChatToast(final ToastManager toasts, final Toast toast, final Operation<Void> original) {
        if (!BedrockInputPermissions.isBedrockConnection()) original.call(toasts, toast);
    }
}

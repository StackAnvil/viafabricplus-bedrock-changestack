/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.viaversion.viafabricplus.bedrock.screen.form.BedrockNativeForms;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class MixinNativeFormConnection {
    @Inject(method = "handleClearDialog", at = @At("TAIL"), require = 1)
    private void clearNativeForm(final ClientboundClearDialogPacket packet, final CallbackInfo ci) {
        if ((Object) this instanceof ClientPacketListener owner) BedrockNativeForms.clearDialog(owner);
    }
}

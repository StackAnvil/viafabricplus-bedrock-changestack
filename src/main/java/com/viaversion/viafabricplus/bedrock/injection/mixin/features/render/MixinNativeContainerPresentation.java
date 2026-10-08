/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.screen.container.BedrockNativeContainers;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class MixinNativeContainerPresentation {
    @Inject(method = "handleContainerContent", at = @At("RETURN"))
    private void afterContents(
            final ClientboundContainerSetContentPacket packet, final CallbackInfo callback) {
        BedrockNativeContainers.contents(
                ((ClientPacketListener) (Object) this).getConnection(), packet.containerId());
    }
}

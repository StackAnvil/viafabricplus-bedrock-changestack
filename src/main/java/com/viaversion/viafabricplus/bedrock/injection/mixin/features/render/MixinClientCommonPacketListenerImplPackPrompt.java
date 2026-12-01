/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.raphimc.viabedrock.ViaBedrock;
import net.raphimc.viabedrock.api.resourcepack.http.ResourcePackHttpServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class MixinClientCommonPacketListenerImplPackPrompt {

    /**
     * ViaBedrock serves only the packs that the player chose to download, plus cached and built-in packs. The Bedrock
     * download dialog already asked, so Java does not prompt again. A server set to Disabled still declines.
     */
    @ModifyVariable(method = "handleResourcePackPush", at = @At("STORE"))
    private ServerData.ServerPackStatus viaFabricPlusBedrock$skipSecondPrompt(final ServerData.ServerPackStatus status,
                                                                              @Local(argsOnly = true) final ClientboundResourcePackPushPacket packet) {
        final ResourcePackHttpServer server = ViaBedrock.getResourcePackServer();
        if (status == ServerData.ServerPackStatus.PROMPT && server != null && server.getServedPack(packet.url()) != null) {
            // Java's prompt allows server packs when accepted; without that, the pushed pack never starts downloading.
            Minecraft.getInstance().getDownloadedPackSource().allowServerPacks();
            return ServerData.ServerPackStatus.ENABLED;
        }
        return status;
    }

}

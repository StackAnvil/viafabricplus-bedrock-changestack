/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.inventory.BedrockCartographyContext;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
import com.viaversion.viafabricplus.bedrock.render.hud.BedrockScoreboardImages;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class MixinBedrockRenderingConnection {
    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void clearNativeMetadata(final DisconnectionDetails details, final CallbackInfo ci) {
        BedrockCartographyContext.clear();
        BedrockRenderingMetadata.clear();
        BedrockScoreboardImages.clear();
    }
}

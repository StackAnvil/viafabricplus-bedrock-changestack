/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockNativeResourceTransport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The anonymous pack downloader inside DownloadedPackSource passes Java's 250 MiB server pack cap to its download batch. */
@Mixin(targets = "net.minecraft.client.resources.server.DownloadedPackSource$4")
public abstract class MixinDownloadedPackSourceDownloader {

    @ModifyConstant(method = "download", constant = @Constant(intValue = 262144000))
    private int viaFabricPlusBedrock$nativePayloadCap(final int vanilla) {
        return BedrockNativeResourceTransport.maxPackSize(vanilla);
    }

}

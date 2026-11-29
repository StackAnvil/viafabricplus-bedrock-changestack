/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.core.connection;

import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.viaversion.viafabricplus.bedrock.protocoltranslator.ServedResourcePacks;
import java.net.Proxy;
import java.net.URL;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.util.HttpUtil;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Supplies converted Bedrock packs from memory before Java looks for a cached download. */
@Mixin(HttpUtil.class)
public abstract class MixinHttpUtil {

    @Inject(method = "downloadFile", at = @At("HEAD"))
    private static void viaFabricPlusBedrock$cacheServedPack(final Path targetDir, final URL url, final Map<String, String> headers,
                                                            final HashFunction hashFunction, final @Nullable HashCode requestedHash,
                                                            final int maxSize, final Proxy proxy, final HttpUtil.DownloadProgressListener listener,
                                                            final CallbackInfoReturnable<Path> cir) {
        ServedResourcePacks.cache(targetDir, url, requestedHash == null ? null : requestedHash.toString());
    }

}

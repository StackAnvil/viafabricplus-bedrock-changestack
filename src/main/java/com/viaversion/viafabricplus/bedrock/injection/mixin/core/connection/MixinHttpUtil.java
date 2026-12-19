/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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

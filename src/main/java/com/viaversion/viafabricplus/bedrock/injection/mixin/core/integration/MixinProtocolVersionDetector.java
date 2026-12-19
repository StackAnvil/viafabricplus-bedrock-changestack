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

package com.viaversion.viafabricplus.bedrock.injection.mixin.core.integration;

import com.viaversion.viafabricplus.bedrock.injection.access.IServerAddress;
import com.viaversion.viafabricplus.bedrock.protocoltranslator.network.NetherNetHttpProbe;
import com.viaversion.viafabricplus.protocoltranslator.util.ProtocolVersionDetector;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.net.InetSocketAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ProtocolVersionDetector.class, remap = false)
public abstract class MixinProtocolVersionDetector {

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private static void detectBedrock(final ServerAddress serverAddress, final InetSocketAddress socketAddress,
                                      final ProtocolVersion clientVersion, final CallbackInfoReturnable<ProtocolVersion> cir) {
        // ViaFabricPlus detects versions with a Java status request, which Bedrock servers never answer.
        // Probe the HTTP NetherNet endpoint first: it answers quickly on both Bedrock and Java servers.
        if (((IServerAddress) (Object) serverAddress).viaFabricPlusBedrock$getNetherNetAddress() != null
            || NetherNetHttpProbe.accepts(serverAddress.getHost(), serverAddress.getPort())) {
            cir.setReturnValue(BedrockProtocolVersion.BEDROCK_LATEST);
        }
    }

}

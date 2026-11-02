/*
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.core.connection;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.protocoltranslator.network.ServerBlacklistBypass;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import net.raphimc.viabedrock.protocol.packet.LoginPackets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LoginPackets.class, remap = false)
public abstract class MixinLoginPackets {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/raphimc/viabedrock/api/util/ServerBlacklist;isBlacklisted(Ljava/lang/String;)Z"))
    private static boolean requireConsentForBlacklistedServer(final String hostname, final Operation<Boolean> original,
            @Local(argsOnly = true) final PacketWrapper wrapper) {
        return original.call(hostname) && !wrapper.user().has(ServerBlacklistBypass.class);
    }
}

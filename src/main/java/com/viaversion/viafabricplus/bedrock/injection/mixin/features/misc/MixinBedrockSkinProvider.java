/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.misc;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.party.BedrockPartyService;
import com.viaversion.viaversion.api.connection.UserConnection;

import net.raphimc.viabedrock.protocol.provider.SkinProvider;
import net.raphimc.viabedrock.protocol.storage.AuthData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** Native login associates players with their party before the cookie handshake. */
@Mixin(value = SkinProvider.class, remap = false)
public abstract class MixinBedrockSkinProvider {
    @Inject(method = "getClientPlayerSkin", at = @At("RETURN"))
    private void addPartyClaims(
            final UserConnection user, final CallbackInfoReturnable<Map<String, Object>> cir) {
        final var addon = ViaFabricPlusBedrock.impl();
        if (addon == null || addon.account() == null) return;
        final var account = addon.account().get();
        final var party = BedrockPartyService.current(account);
        final var auth = user.get(AuthData.class);
        if (account == null
                || party == null
                || auth == null
                || !account.getSessionKeyPair()
                        .getPublic()
                        .equals(auth.getSessionKeyPair().getPublic())) return;
        final var profile = account.getXboxUserProfile().getCached();
        if (profile == null) return;
        final Map<String, Object> claims = cir.getReturnValue();
        claims.put("PartyId", party.id());
        claims.put("IsPartyLeader", profile.getId().equals(party.leaderXuid()));
    }
}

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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeHudInputs;

/** HUD scene inputs that the client resolves with its confirmed UI program. */
public record NativeHudPayload(NativeHudInputs inputs) implements CustomPacketPayload {
    static Type<NativeHudPayload> type(final Kind kind) {
        return new Type<>(Identifier.parse(NativeHudInputs.Kind.valueOf(kind.name()).channel()));
    }

    static boolean enabled(final Kind kind) {
        return switch (kind) {
            case ROOT -> FeelFeature.NATIVE_BOSS_BARS.enabled();
            case SCOREBOARD -> FeelFeature.NATIVE_SIDEBAR.enabled();
            case CHAT -> FeelFeature.NATIVE_CHAT.enabled();
            case TOAST -> FeelFeature.NATIVE_TOASTS.enabled();
            case TITLE -> FeelFeature.NATIVE_TITLES.enabled();
            case ACTIONBAR, JUKEBOX, POPUP, TIP -> FeelFeature.NATIVE_ACTIONBAR.enabled();
            default -> true; // Keep notifications that have no equivalent Java route.
        };
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, NativeHudPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeHudInputs.TYPE.write(buffer, payload.inputs),
        buffer -> new NativeHudPayload(NativeHudInputs.TYPE.read(buffer)));

    public enum Kind { ROOT, SCOREBOARD, CHAT, TITLE, ACTIONBAR, TOAST, MATCHMAKING, JUKEBOX, POPUP, TIP }

    public Kind kind() { return Kind.valueOf(this.inputs.kind().name()); }

    @Override public Type<NativeHudPayload> type() { return type(kind()); }
}

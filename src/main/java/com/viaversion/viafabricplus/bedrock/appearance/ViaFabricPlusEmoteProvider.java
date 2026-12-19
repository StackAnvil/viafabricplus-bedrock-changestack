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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viaversion.api.connection.UserConnection;

import net.minecraft.client.Minecraft;
import net.raphimc.viabedrock.protocol.provider.EmoteProvider;

import java.util.UUID;

public final class ViaFabricPlusEmoteProvider extends EmoteProvider {
    @Override
    public boolean isEmoting(final UserConnection user) {
        return BedrockEmotePlayback.isLocalEmoting(user);
    }

    @Override
    public void play(
            final UserConnection user,
            final UUID player,
            final UUID emote,
            final long lengthTicks,
            final int flags) {
        Minecraft.getInstance()
                .execute(
                        () ->
                                BedrockEmotePlayback.receive(
                                        user, player, emote, lengthTicks, flags));
    }

    @Override
    public void setAvailable(final UserConnection user, final UUID player, final UUID[] emotes) {
        final UUID[] copy = emotes.clone();
        Minecraft.getInstance().execute(() -> BedrockEmotePlayback.available(user, player, copy));
    }
}

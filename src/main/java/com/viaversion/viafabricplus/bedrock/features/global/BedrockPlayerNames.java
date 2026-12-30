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

package com.viaversion.viafabricplus.bedrock.features.global;

import com.mojang.authlib.GameProfile;
import com.viaversion.viafabricplus.ViaFabricPlus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;

/**
 * ViaBedrock uses invisible profile names. The roster can arrive before the player entity
 * and its display name can differ from the name tag on the player's team.
 */
public final class BedrockPlayerNames {

    private static final String TEAM_PREFIX = "vb_";

    private BedrockPlayerNames() {
    }

    public static boolean isBedrockConnection() {
        return ViaFabricPlus.api().targetVersion().equals(BedrockProtocolVersion.BEDROCK_LATEST);
    }

    public static String visibleName(final GameProfile profile) {
        final ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || !isBedrockConnection()) {
            return profile.name();
        }
        return visibleName(connection.getPlayerInfo(profile.id()), profile.name());
    }

    static String visibleName(final PlayerInfo info, final String profileName) {
        if (info == null) {
            return profileName;
        }
        final Component displayName = info.getTabListDisplayName();
        if (displayName != null) {
            final String name = displayName.getString();
            if (!name.isEmpty()) {
                return name;
            }
        }
        final PlayerTeam team = info.getTeam();
        if (team == null || !team.getName().startsWith(TEAM_PREFIX)) {
            return profileName;
        }
        final String name = team.getPlayerPrefix().getString();
        return name.isEmpty() ? profileName : name;
    }

}

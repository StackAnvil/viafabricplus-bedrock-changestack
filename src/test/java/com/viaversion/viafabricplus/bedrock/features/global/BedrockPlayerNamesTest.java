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

import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

final class BedrockPlayerNamesTest {

    // ViaBedrock's encodeUuid output: section signs followed by raw bytes, which render as nothing.
    private static final String ENCODED = "§\u0001§\u0002§\u0003§\u0004";

    @Test
    void showsTheBedrockNameFromThePlayersTeamInsteadOfTheInvisibleProfileName() {
        assertEquals("Steve Bedrock", BedrockPlayerNames.visibleName(info("vb_42", Component.literal("Steve Bedrock")), ENCODED));
    }

    @Test
    void keepsTheProfileNameOutsideViaBedrockTeamsOrWithoutAName() {
        assertEquals("JavaPlayer", BedrockPlayerNames.visibleName(info("red", Component.literal("[Red] ")), "JavaPlayer"));
        assertEquals(ENCODED, BedrockPlayerNames.visibleName(info("vb_42", Component.empty()), ENCODED));
        assertEquals(ENCODED, BedrockPlayerNames.visibleName(mock(PlayerInfo.class), ENCODED));
        assertEquals(ENCODED, BedrockPlayerNames.visibleName(null, ENCODED));
    }

    private static PlayerInfo info(final String teamName, final Component prefix) {
        final PlayerTeam team = mock(PlayerTeam.class);
        when(team.getName()).thenReturn(teamName);
        when(team.getPlayerPrefix()).thenReturn(prefix);
        final PlayerInfo info = mock(PlayerInfo.class);
        when(info.getTeam()).thenReturn(team);
        return info;
    }

}

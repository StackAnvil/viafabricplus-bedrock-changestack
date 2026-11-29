/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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

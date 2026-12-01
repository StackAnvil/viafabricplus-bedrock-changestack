/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockStatusLinesTest {

    @Test
    void daysPlayedStacksDirectlyBelowCoordinatesWithNativePadding() {
        assertEquals(List.of(new BedrockStatusLines.Box(0, 0, 106, 11), new BedrockStatusLines.Box(0, 11, 76, 22)),
            BedrockStatusLines.layout(List.of(100, 70), 9));
    }

    @Test
    void theDeathRouteHidesThePositionLine() {
        // A paired 1.26.60.5 capture shows no position line behind the death route.
        assertEquals(List.of("Days played: 3"),
            BedrockStatusLines.texts(Optional.of("Position: 30, 60, 30"), Optional.of("Days played: 3"), true));
        assertEquals(List.of("Position: 30, 60, 30", "Days played: 3"),
            BedrockStatusLines.texts(Optional.of("Position: 30, 60, 30"), Optional.of("Days played: 3"), false));
    }
}

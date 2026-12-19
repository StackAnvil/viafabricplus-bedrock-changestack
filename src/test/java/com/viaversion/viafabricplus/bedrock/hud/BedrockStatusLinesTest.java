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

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

import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class NativeUiHungerTest {
    @Test
    void overfilledHungerShowsTenIconsButUsesTheActualFoodLevelForShakeTiming() {
        assertEquals(new NativeUiHunger.Row(10, false, false), NativeUiHunger.Row.layout(25, 0, 61));
        assertEquals(new NativeUiHunger.Row(10, false, true), NativeUiHunger.Row.layout(25, 0, 76));
        assertEquals(new NativeUiHunger.Row(10, false, false), NativeUiHunger.Row.layout(25, 1, 76));
    }

    @Test
    void nestedHungerRowKeepsOddPointsAndStopsShakingWhenSaturationReturns() {
        final var root = NativeUiScene.parse("""
            {"format":2,"root":{"type":"panel","children":[{"type":"custom","renderer":"hunger_renderer","size":[1,1]}]}}
            """, Set.of()).root();
        assertEquals(1, root.children().size());
        assertEquals(new NativeUiHunger.Row(4, true, false), NativeUiHunger.Row.layout(9, 0, 27));
        assertEquals(new NativeUiHunger.Row(4, true, true), NativeUiHunger.Row.layout(9, 0, 28));
        assertEquals(new NativeUiHunger.Row(4, true, false), NativeUiHunger.Row.layout(9, 1, 28));
        assertEquals(new NativeUiHunger.Row(0, false, true), NativeUiHunger.Row.layout(0, 0, 4));
        assertEquals(new NativeUiHunger.Row(10, false, false), NativeUiHunger.Row.layout(25, 1, 1));
    }
}

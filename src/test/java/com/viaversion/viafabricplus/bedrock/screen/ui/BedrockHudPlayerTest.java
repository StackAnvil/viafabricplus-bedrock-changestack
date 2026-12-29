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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BedrockHudPlayerTest {

    @Test
    void releasingCrouchShowsTheStandingPlayerForOneSecond() {
        final var hud = new BedrockHudPlayer();
        assertFalse(hud.visible(7, 0, false));
        assertTrue(hud.visible(7, 1, true));
        assertTrue(hud.visible(7, 50, true));
        assertTrue(hud.visible(7, 69, false));
        assertFalse(hud.visible(7, 70, false));
    }

    @Test
    void aNewPlayerDoesNotInheritThePreviousPlayersPoseTimer() {
        final var hud = new BedrockHudPlayer();
        assertTrue(hud.visible(7, 30, true));
        assertFalse(hud.visible(8, 31, false));
        assertTrue(hud.visible(8, 33, true));
        assertFalse(hud.visible(8, 1, false));
    }
}

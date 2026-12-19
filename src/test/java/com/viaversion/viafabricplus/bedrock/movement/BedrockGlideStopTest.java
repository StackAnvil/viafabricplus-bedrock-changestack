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

package com.viaversion.viafabricplus.bedrock.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockGlideStopTest {
    @Test
    void jumpPressStopsAGlideFromTheEleventhFrameAfterItsStart() {
        // Paired 1.26.60.5 captures: presses 5, 9 and 10 frames after StartGliding kept the glide;
        // presses 11, 20 and 22 frames after it sent StopGliding on the press frame.
        for (final int frames : new int[]{0, 5, 9, 10}) {
            assertFalse(BedrockGlideStop.stopsOnJumpPress(frames), "frame " + frames);
        }
        for (final int frames : new int[]{11, 20, 22}) {
            assertTrue(BedrockGlideStop.stopsOnJumpPress(frames), "frame " + frames);
        }
    }
}

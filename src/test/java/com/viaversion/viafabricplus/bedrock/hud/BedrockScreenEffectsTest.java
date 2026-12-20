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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockScreenEffectsTest {

    @Test
    void laterArrivalsDoNotRestartTheCurrentAnimationOrSkipUnknownEffects() {
        final var effects = new BedrockScreenEffects();
        effects.enqueue(29);
        for (int i = 0; i < 39; i++) effects.tick();
        effects.enqueue(-1);
        effects.enqueue(28);
        assertEquals(29, effects.current());
        effects.tick();
        assertEquals(-1, effects.current());
        for (int i = 0; i < 39; i++) effects.tick();
        assertEquals(-1, effects.current());
        effects.tick();
        assertEquals(28, effects.current());
        effects.tick();
        effects.clear();
        assertNull(effects.current());
        effects.enqueue(36);
        for (int i = 0; i < 39; i++) effects.tick();
        assertEquals(36, effects.current());
        effects.tick();
        assertNull(effects.current());
    }

    @Test
    void iconGrowsFromFiftyGuiUnitsAndTurnsThroughItsBackFace() {
        assertEquals(50, BedrockScreenEffects.projection(0, 854, 480).m00(), 0.5);
        assertTrue(BedrockScreenEffects.projection(0.025F, 854, 480).determinant() < 0);
        assertTrue(BedrockScreenEffects.projection(0.5F, 854, 480).m00() > 220);
    }

    @Test
    void tiltedIconStaysInsideTheSmallestJavaViewport() {
        for (int i = 0; i <= 160; i++) {
            final var pose = BedrockScreenEffects.projection(i / 160F, 320, 240);
            for (float x : new float[]{-0.5F, 0.5F}) {
                for (float y : new float[]{-0.75F, 0.25F}) {
                    assertTrue(Math.abs(pose.m00() * x + pose.m10() * y) <= 160);
                    assertTrue(Math.abs(pose.m01() * x + pose.m11() * y) <= 120);
                }
            }
        }
    }
}

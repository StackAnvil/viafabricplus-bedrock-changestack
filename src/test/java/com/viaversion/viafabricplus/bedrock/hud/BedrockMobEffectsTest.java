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

import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockMobEffectsTest {
    @Test
    void reapplyingAnEffectReversesItsExitWithoutMovingTheNextIcon() {
        final var motion = new BedrockMobEffects.Motion();
        final var both = Set.of(17, 1);
        motion.tick(both);
        assertEquals(27F, motion.offset(1, 0));
        assertEquals(54F, motion.offset(17, 1));
        for (int tick = 1; tick < 8; tick++) motion.tick(both);
        assertEquals(0F, motion.offset(1, 0));
        motion.tick(Set.of(17));
        assertEquals(1, motion.slot(17));
        assertEquals(.36F, motion.offset(1, 0), .0001F);
        motion.tick(both);
        assertEquals(0F, motion.offset(1, 0));
        for (int tick = 0; tick < 16; tick++) motion.tick(Set.of(17));
        assertEquals(1, motion.slot(17));
        motion.tick(Set.of(17));
        assertEquals(-1, motion.slot(1));
        assertEquals(0, motion.slot(17));
    }

    @Test
    void shortEffectsPulseUnlessAmbientOrInfinite() {
        assertEquals(1F, BedrockMobEffects.opacity(200, false));
        assertEquals(.25F, BedrockMobEffects.opacity(195, false), .0001F);
        assertEquals(.75F, BedrockMobEffects.opacity(190, false), .0001F);
        assertEquals(1F, BedrockMobEffects.opacity(195, true));
        assertEquals(1F, BedrockMobEffects.opacity(-1, false));
    }
}

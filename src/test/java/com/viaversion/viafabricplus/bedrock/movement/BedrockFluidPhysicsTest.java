/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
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

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockFluidPhysicsTest {

    @Test
    void verticalInsetPreservesTheCenterAndNeverExpandsShortBoxes() {
        for (final double height : new double[]{0, 0.2, 0.6, 0.8, 1.0, 1.8}) {
            final AABB original = new AABB(-0.3, 104.7, -0.3, 0.3, 104.7 + height, 0.3);
            final AABB adjusted = BedrockFluidPhysics.interactionBox(original);
            assertEquals(original.getCenter().y, adjusted.getCenter().y, 1E-12);
            assertEquals(Math.max(0, height - 0.8), adjusted.getYsize(), 1E-12);
            assertTrue(adjusted.minY >= original.minY);
            assertTrue(adjusted.maxY <= original.maxY);
            assertEquals(original.minX, adjusted.minX);
            assertEquals(original.maxX, adjusted.maxX);
            assertEquals(original.minZ, adjusted.minZ);
            assertEquals(original.maxZ, adjusted.maxZ);
        }
    }

}

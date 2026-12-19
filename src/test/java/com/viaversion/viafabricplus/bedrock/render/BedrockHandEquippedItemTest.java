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

package com.viaversion.viafabricplus.bedrock.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class BedrockHandEquippedItemTest {
    /**
     * A sword icon runs from the hilt in its lower left corner to the tip in its upper right corner. In Java model
     * space, X points from the right arm toward the chest, Y points down and Z points backward. The rise is what the
     * capture-fitted transform produces relative to the item bone, not a native measurement.
     */
    @Test
    void fittedSwordTransformKeepsTheBladeInTheArmsForwardPlane() {
        final var transform = BedrockHandEquippedItem.transform();
        final Vector3f hilt = transform.transformPosition(new Vector3f(-.5F, -.5F, 0F));
        final Vector3f tip = transform.transformPosition(new Vector3f(.5F, .5F, 0F));
        final Vector3f blade = tip.sub(hilt, new Vector3f());

        assertEquals(.625F * (float) Math.sqrt(2), blade.length(), 1E-5F);
        blade.normalize();
        assertEquals(0F, blade.x, 1E-5F);
        assertEquals(55F, (float) Math.toDegrees(Math.atan2(-blade.y, -blade.z)), 1E-3F);
        // The fitted icon faces sideways, so a front view shows only its edge.
        final Vector3f normal = transform.transformDirection(new Vector3f(0F, 0F, 1F)).normalize();
        assertEquals(1F, Math.abs(normal.x), 1E-5F);

        // The icon center sits level with the item bone, 0.1 block toward the chest and 0.36 block forward.
        final Vector3f center = transform.transformPosition(new Vector3f());
        assertEquals(.1F, center.x, 1E-5F);
        assertEquals(-.0115F, center.y, 1E-4F);
        assertEquals(-.362F, center.z, 1E-3F);
    }
}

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

package com.viaversion.viafabricplus.bedrock.render.shapes;

import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.PrimitiveShapesMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockPrimitiveShapesTest {

    @AfterEach
    void clear() {
        BedrockPrimitiveShapes.clear();
    }

    @Test
    void replacesRemovesAndClearsShapesById() {
        BedrockPrimitiveShapes.apply(new PrimitiveShapesMessage(false, new long[0], List.of(shape(1L, -1, 0F), shape(2L, -1, 0F))));
        BedrockPrimitiveShapes.apply(new PrimitiveShapesMessage(false, new long[]{1L}, List.of(shape(2L, -1, 0F))));
        assertEquals(1, BedrockPrimitiveShapes.size());

        BedrockPrimitiveShapes.apply(new PrimitiveShapesMessage(true, new long[0], List.of(shape(3L, -1, 0F))));
        assertEquals(1, BedrockPrimitiveShapes.size(), "clear applies before the shown list");
    }

    @Test
    void hidesAttachedShapesUntilTheirEntityExists() {
        assertNull(BedrockPrimitiveShapes.origin(shape(1L, 42, 0F), id -> null, 0F));
        assertEquals(new Vec3(1D, 2D, 3D), BedrockPrimitiveShapes.origin(shape(1L, -1, 0F), id -> null, 0F));
    }

    @Test
    void cullsShapesAtTheirMaximumRenderDistance() {
        final Vec3 origin = new Vec3(1D, 2D, 3D);
        assertTrue(BedrockPrimitiveShapes.inRange(shape(1L, -1, 0F), origin, new Vec3(1000D, 2D, 3D)));
        assertTrue(BedrockPrimitiveShapes.inRange(shape(1L, -1, 10F), origin, new Vec3(10.9D, 2D, 3D)));
        assertFalse(BedrockPrimitiveShapes.inRange(shape(1L, -1, 10F), origin, new Vec3(11D, 2D, 3D)));
    }

    @Test
    void drawsLinesOpaqueLikeTheNativeDebugMaterial() {
        assertEquals(0xFF112233, BedrockPrimitiveShapes.opaque(0x10112233));
    }

    private static PrimitiveShapesMessage.Shape shape(final long id, final int attachedJavaId, final float maxRenderDistance) {
        return new PrimitiveShapesMessage.Shape(id, attachedJavaId, 1D, 2D, 3D, 0x80FF0000, maxRenderDistance, new float[]{0F, 0F, 0F, 1F, 0F, 0F});
    }
}

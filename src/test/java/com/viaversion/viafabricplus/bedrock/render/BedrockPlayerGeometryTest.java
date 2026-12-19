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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockPlayerGeometryTest {
    @Test
    void preservesAuthoredBonesWhenTheSkinUsesTheStandardGeometryName() {
        final var geometry = PlayerSkinGeometry.classicGeometry("geometry.humanoid.custom", """
                {"format_version":"1.12.0","minecraft:geometry":[{
                    "description":{"identifier":"geometry.humanoid.custom","texture_width":128,"texture_height":128},
                    "bones":[{"name":"hat","pivot":[0,24,0],"cubes":[{"origin":[-4,24,-4],"size":[8,4,8],"uv":[0,0]}]}]
                }]}
                """);
        assertNotNull(geometry);
        assertEquals(128F, geometry.model().getTextureSize().getX());
        assertEquals(1, geometry.model().getParents().size());
        assertEquals("hat", geometry.model().getParents().getFirst().getName());
        assertEquals(1, geometry.model().getParents().getFirst().getCubes().size());
    }

    @Test
    void usesTheOrdinaryPlayerFallbackWhenNoGeometryWasSupplied() {
        assertNull(PlayerSkinGeometry.classicGeometry("geometry.humanoid.customSlim", ""));
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockPlayerGeometryTest {
    @Test
    void preservesAuthoredBonesWhenTheSkinUsesTheStandardGeometryName() {
        final var geometry = BedrockPlayerSkins.classicGeometry("geometry.humanoid.custom", """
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
        assertNull(BedrockPlayerSkins.classicGeometry("geometry.humanoid.customSlim", ""));
    }
}

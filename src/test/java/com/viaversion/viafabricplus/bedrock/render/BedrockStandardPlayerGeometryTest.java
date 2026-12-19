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

import net.raphimc.viabedrock.protocol.BedrockProtocol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockStandardPlayerGeometryTest {
    @Test
    void resolvesBothAnimatedClassicModelsWithoutLocalProtocolMappings() {
        assertNull(BedrockProtocol.MAPPINGS.getBedrockSkinPacks());
        final var wide = BedrockPlayerSkins.standardGeometry(false);
        final var slim = BedrockPlayerSkins.standardGeometry(true);
        assertNotNull(wide);
        assertNotNull(slim);
        assertEquals(64F, wide.model().getTextureSize().getX());
        assertEquals(64F, slim.model().getTextureSize().getX());
        assertEquals(4F, armWidth(wide));
        assertEquals(3F, armWidth(slim));
        assertNull(BedrockProtocol.MAPPINGS.getBedrockSkinPacks());
    }

    private static float armWidth(final PlayerSkinGeometry.Geometry geometry) {
        return geometry.model().getParents().stream()
                .filter(bone -> bone.getName().equalsIgnoreCase("rightarm"))
                .findFirst().orElseThrow().getCubes().values().iterator().next().getSize().getX();
    }
}

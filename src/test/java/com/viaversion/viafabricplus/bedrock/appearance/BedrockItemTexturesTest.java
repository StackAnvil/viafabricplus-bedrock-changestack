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

package com.viaversion.viafabricplus.bedrock.appearance;

import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockItemTexturesTest {
    @Test
    void bundledItemIconsResolveByIdentifierPathAndListedExceptions() throws Exception {
        Assumptions.assumeTrue(BedrockItemTextures.class.getResource("/assets/viafabricplus-bedrock/builtin/manifest.json") != null);
        final var icons = BedrockItemTextures.of(BedrockActorDependencies.merge(BedrockBuiltinAssets.load().library(), List.of()));
        final var diamond = icons.icon("minecraft:diamond");
        assertNotNull(diamond);
        assertEquals("textures/items/diamond", diamond.path());
        assertEquals(16, diamond.image().getWidth());
        // The golden spear's icon key differs from its identifier.
        assertNotNull(icons.icon("minecraft:golden_spear"));
        assertNull(icons.icon("minecraft:not_an_item"));
        assertNotNull(icons.image("textures/misc/enchanted_item_glint"));
    }
}

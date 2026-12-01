/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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

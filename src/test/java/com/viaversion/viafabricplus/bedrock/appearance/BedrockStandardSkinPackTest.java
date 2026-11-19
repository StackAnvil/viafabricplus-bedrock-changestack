/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockStandardSkinPackTest {
    @Test
    void aStarterSkinRecipeResolvesToTheSameSkinAsTheNativeStandardPack() {
        // Account recipes store "<pack>.<index>". Native 1.26.60 lists Steve, Alex, Ari, Efe, Kai, Makena, Noor, Sunny, Zuri.
        final var pack = BedrockClassicAssets.loadStandard().join();
        final var alex = pack.skins().stream().filter(skin -> skin.index() == 1).findFirst().orElseThrow();
        assertEquals(BedrockClassicAssets.STANDARD_PACK + ".1", alex.recipeId());
        assertEquals("Alex", alex.localizationName());
        assertTrue(alex.slim());
        assertEquals("Noor", pack.skins().stream().filter(skin -> skin.index() == 6).findFirst().orElseThrow().localizationName());
    }
}

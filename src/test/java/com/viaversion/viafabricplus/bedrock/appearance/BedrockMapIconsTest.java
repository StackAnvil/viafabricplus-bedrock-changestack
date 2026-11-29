/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BedrockMapIconsTest {

    @Test
    void atlasTypesSelectTheirNativeCellAndStructuresTheirOwnTexture() {
        // SmallSquareWhite (13) is the second cell of the fourth row of textures/map/map_icons.
        assertEquals(new BedrockMapIcons.Region(BedrockMapIcons.ATLAS, 0.25F, 0.75F, 0.5F, 1F), BedrockMapIcons.region(13));
        assertEquals(new BedrockMapIcons.Region(BedrockMapIcons.ATLAS, 0.75F, 0.25F, 1F, 0.5F), BedrockMapIcons.region(7));
        assertEquals(new BedrockMapIcons.Region("textures/map/abandoned_camp", 0, 0, 1, 1), BedrockMapIcons.region(25));
        assertEquals("textures/map/mineshaft", BedrockMapIcons.region(27).path());
        assertEquals("textures/map/warm_ocean_ruins", BedrockMapIcons.region(29).path());
    }

    @Test
    void hiddenAndUnknownTypesKeepTheJavaIcon() {
        assertNull(BedrockMapIcons.region(16));
        assertNull(BedrockMapIcons.region(30));
    }
}

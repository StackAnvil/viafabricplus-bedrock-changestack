/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockSwingDurationTest {

    @Test
    void hasteShortensAndMiningFatigueLengthensTheSwingLikeNative() {
        assertEquals(6, BedrockPlayerSkins.modifiedSwingTicks(6, -1, -1));
        assertEquals(4, BedrockPlayerSkins.modifiedSwingTicks(6, 1, -1));
        assertEquals(8, BedrockPlayerSkins.modifiedSwingTicks(6, -1, 0));
        assertEquals(5, BedrockPlayerSkins.modifiedSwingTicks(6, 0, 2), "haste wins over mining fatigue");
    }

}

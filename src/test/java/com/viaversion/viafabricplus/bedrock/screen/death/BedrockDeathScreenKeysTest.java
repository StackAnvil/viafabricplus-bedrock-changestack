/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.death;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockDeathScreenKeysTest {
    @Test
    void aKeyHeldThroughRespawnNeedsANewPressButLaterScreensRestoreHeldKeys() {
        // Native 1.26.60.5 on BDS 1.26.66.1 sent no sneak input after respawn while sneak stayed held through death.
        assertTrue(BedrockDeathScreenKeys.restoresHeldKeys());
        BedrockDeathScreenKeys.closed();
        assertFalse(BedrockDeathScreenKeys.restoresHeldKeys());
        assertTrue(BedrockDeathScreenKeys.restoresHeldKeys());
    }
}

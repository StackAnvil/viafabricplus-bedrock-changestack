/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The eight original Bedrock 1.26.60.5 FinalizeMove callback 0x145dd9980 cases. */
final class BedrockGroundStateTest {

    @Test
    void keepsPriorGroundOnlyForExactlyZeroVerticalRequests() {
        assertTrue(BedrockGroundState.ground(true, 0F, 0F));
        assertFalse(BedrockGroundState.ground(false, 0F, 0F));
        assertTrue(BedrockGroundState.ground(true, -0F, -0F));
        assertFalse(BedrockGroundState.ground(true, -1E-8F, 0F));
    }

    @Test
    void replacesGroundFromVerticalMovementAndContact() {
        assertFalse(BedrockGroundState.ground(true, 0.02F, 0.02F));
        assertFalse(BedrockGroundState.ground(true, -0.08F, -0.08F));
        assertTrue(BedrockGroundState.ground(false, -0.08F, 0F));
        assertFalse(BedrockGroundState.ground(false, 0.08F, 0F));
    }
}

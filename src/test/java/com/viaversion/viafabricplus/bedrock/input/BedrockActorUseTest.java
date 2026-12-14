/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.world.InteractionHand;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockActorUseTest {

    @Test
    void onlyAnActorUseWithoutInteractTextContinuesToTheAirUse() {
        // Native 1.26.60.5 captures on a cow and a husk.
        assertTrue(BedrockActorUse.continuesToAirUse(InteractionHand.MAIN_HAND, false, ""), "stone");
        assertFalse(BedrockActorUse.continuesToAirUse(InteractionHand.MAIN_HAND, false, "action.interact.feed"), "wheat");
        assertTrue(BedrockActorUse.continuesToAirUse(InteractionHand.MAIN_HAND, false, "action.interact.fishing"), "fishing rod");
        assertFalse(BedrockActorUse.continuesToAirUse(InteractionHand.MAIN_HAND, true, ""), "empty hand");
        // Without the Bedrock connection state the Java result stands.
        assertFalse(BedrockActorUse.continuesToAirUse(InteractionHand.MAIN_HAND, false, null));
    }
}

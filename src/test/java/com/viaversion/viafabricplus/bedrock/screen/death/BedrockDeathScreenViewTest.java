/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.death;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockDeathScreenViewTest {
    @Test
    void freeHeightIsSplitThreeFiveTwoAroundTheMessageAndActions() {
        final var reason = List.of(new BedrockDeathScreenText.Line(List.of(new BedrockDeathScreenText.Span("x", 0, 0)), 5));
        // A 427x240 GUI: a 20px title, one 10px reason line and 56px of actions leave 154px.
        final var layout = BedrockDeathScreenView.layout(427, 240, reason);
        assertEquals(133.5F, layout.mainX());
        assertEquals(46.2F, layout.titleTop(), 1e-4);
        assertEquals(66.2F, layout.reasonTop(), 1e-4);
        assertEquals(153.2F, layout.primaryTop(), 1e-4);
        assertEquals(179.2F, layout.secondaryTop(), 1e-4);
        assertEquals(186F, layout.progressImageTop());
        assertEquals(198F, layout.progressTextTop());
        assertTrue(layout.inPrimary(214, 153.2F + 23));
        assertFalse(layout.inPrimary(214, 153.2F + 24));
        assertTrue(layout.inSecondary(133.5F, 179.2F));
    }

    @Test
    void radialBackgroundGoesFromDimBlackToDarkRed() {
        assertEquals(0x66000000, BedrockDeathScreenView.Gradient.color(200, 100, 400, 200, 1, 1));
        assertEquals(0xCC2D0404, BedrockDeathScreenView.Gradient.color(400, 100, 400, 200, 1, 1));
        assertEquals(0xCC2D0404, BedrockDeathScreenView.Gradient.color(0, 0, 400, 200, 1, 1));
        // At three times the screen, the screen edge is a third of the way out.
        final int edge = BedrockDeathScreenView.Gradient.color(400, 100, 400, 200, 3, 1);
        assertEquals(0x88, edge >>> 24);
        // Premultiplied interpolation halfway out: rgba(30, 2.67, 2.67, 0.6).
        assertEquals(0x991E0303, BedrockDeathScreenView.Gradient.color(300, 100, 400, 200, 1, 1));
        assertEquals(0x33000000, BedrockDeathScreenView.Gradient.color(200, 100, 400, 200, 1, .5F));
    }
}

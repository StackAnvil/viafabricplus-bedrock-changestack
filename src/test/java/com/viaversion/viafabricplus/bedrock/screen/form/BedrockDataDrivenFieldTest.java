/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import java.util.function.ToDoubleFunction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockDataDrivenFieldTest {
    // Six units per character stands in for the input face.
    private static final ToDoubleFunction<String> SIX = value -> value.length() * 6;

    @Test
    void theFieldScrollsOnlyAsFarAsTheCaretNeeds() {
        // A 30-unit field shows five characters; a caret at the end of ten shows the last five.
        assertEquals(5, BedrockDataDrivenField.scroll("abcdefghij", 0, 10, 30, SIX));
        // Moving the caret left of the visible text scrolls back to it.
        assertEquals(2, BedrockDataDrivenField.scroll("abcdefghij", 5, 2, 30, SIX));
        // A caret that is already visible keeps the scroll.
        assertEquals(3, BedrockDataDrivenField.scroll("abcdefghij", 3, 6, 30, SIX));
    }

    @Test
    void aClickPlacesTheCaretAtTheNearestCharacterEdge() {
        assertEquals(0, BedrockDataDrivenField.index("abc", 2, SIX));
        assertEquals(1, BedrockDataDrivenField.index("abc", 8, SIX));
        assertEquals(3, BedrockDataDrivenField.index("abc", 40, SIX));
    }
}

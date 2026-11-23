/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viafabricplus.bedrock.screen.form.BedrockFallbackFormScreen.Thumb;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockFallbackFormScreenTest {

    @Test
    void scrollThumbStaysInsideItsTrackAndDisappearsWithoutOne() {
        // A window shorter than the form header leaves no track, including one whose size cancels the scroll range.
        assertNull(BedrockFallbackFormScreen.thumb(0, 40, 0));
        assertNull(BedrockFallbackFormScreen.thumb(-40, 40, 0));
        assertNull(BedrockFallbackFormScreen.thumb(100, 0, 0));
        // A track shorter than the minimum thumb no longer pushes the thumb above the panel.
        assertEquals(new Thumb(0, 10), BedrockFallbackFormScreen.thumb(10, 100, 100));
        assertEquals(new Thumb(50, 50), BedrockFallbackFormScreen.thumb(100, 100, 100));
    }
}

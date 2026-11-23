/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.visual;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockImageCacheTest {

    @Test
    void failedImagesAreForgottenOldestFirstInsteadOfGrowingWithoutBound() {
        try {
            for (int i = 0; i <= 256; i++) BedrockImageCache.FAILED.add("encoded:realm-" + i);
            assertEquals(256, BedrockImageCache.FAILED.size());
            // The oldest failure may load again; recent failures are still not requested every frame.
            assertFalse(BedrockImageCache.FAILED.contains("encoded:realm-0"));
            assertTrue(BedrockImageCache.FAILED.contains("encoded:realm-1"));
            assertTrue(BedrockImageCache.FAILED.contains("encoded:realm-256"));
        } finally {
            BedrockImageCache.FAILED.clear();
        }
    }

    @Test
    void emptyTargetBoxesDrawNothingInsteadOfDividingByZero() {
        for (final boolean contain : new boolean[]{false, true}) {
            assertNull(BedrockImageCache.place(64, 32, 0, 0, contain));
            assertNull(BedrockImageCache.place(64, 32, 0, 20, contain));
            assertNull(BedrockImageCache.place(64, 32, 20, 0, contain));
        }
    }

    @Test
    void coverCropsTheCenterAndContainLetterboxes() {
        assertEquals(new BedrockImageCache.Placement(0, 0, 10, 10, 16, 0, 32, 32),
            BedrockImageCache.place(64, 32, 10, 10, false));
        assertEquals(new BedrockImageCache.Placement(0, 2, 10, 5, 0, 0, 64, 32),
            BedrockImageCache.place(64, 32, 10, 10, true));
    }
}

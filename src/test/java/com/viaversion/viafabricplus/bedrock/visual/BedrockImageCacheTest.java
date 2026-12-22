/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.visual;

import java.io.IOException;
import java.util.Base64;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockImageCacheTest {

    @Test
    void animatedBadgePreservesFrameColorsAndVariableDelays() throws IOException {
        // Two one-pixel frames, red for 50 ms and blue for 150 ms.
        final byte[] gif = Base64.getDecoder().decode(
            "R0lGODlhAQABAPAAAP8AAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQABQAAACwAAAAAAQABAAACAkQBACH5BAAPAAAALAAAAAABAAEAgAAA/wAAAAICRAEAOw==");
        final var animation = BedrockImageCache.animation(gif);
        assertNotNull(animation);
        assertEquals(0xFFFF0000, animation.strip().getRGB(0, 0));
        assertEquals(0xFF0000FF, animation.strip().getRGB(0, 1));
        assertArrayEquals(new int[]{50, 200}, animation.ends());
    }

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

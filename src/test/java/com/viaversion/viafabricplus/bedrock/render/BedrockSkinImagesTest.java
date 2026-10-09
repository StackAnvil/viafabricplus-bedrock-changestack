/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BedrockSkinImagesTest {
    @Test
    void legacyHeadAndHatKeepTheirPixelsAtJavaGlyphCoordinates() {
        for (final int scale : new int[] {1, 2, 4}) {
            final BufferedImage legacy = new BufferedImage(64 * scale, 32 * scale, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < legacy.getHeight(); y++) {
                for (int x = 0; x < legacy.getWidth(); x++) legacy.setRGB(x, y, 0xFF000000 | y << 12 | x);
            }
            final BufferedImage square = BedrockSkinImages.javaHeadTexture(legacy);
            assertEquals(64 * scale, square.getHeight());
            for (final int faceX : new int[] {8, 40}) {
                for (int y = 8 * scale; y < 16 * scale; y++) {
                    for (int x = faceX * scale; x < (faceX + 8) * scale; x++) {
                        assertEquals(legacy.getRGB(x, y), square.getRGB(x, y));
                    }
                }
            }
            assertEquals(0, square.getRGB(8 * scale, 40 * scale));
            assertEquals(32 * scale, legacy.getHeight());
        }
    }

    @Test
    void squareAndCustomAtlasImagesRemainUnchanged() {
        for (final int[] size : new int[][] {{64, 64}, {128, 128}, {32, 32}, {256, 128 + 1}}) {
            final BufferedImage source = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_ARGB);
            assertSame(source, BedrockSkinImages.javaHeadTexture(source));
        }
    }
}

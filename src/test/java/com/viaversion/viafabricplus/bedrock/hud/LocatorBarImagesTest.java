/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.resourcepack.ui.JsonUiProgram;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LocatorBarImagesTest {

    @Test
    void bundledNativeImagesDrawTheBarWithoutAnAcceptedPack() throws Exception {
        // Native 1.26.60.5 ships locator_bg as a 12-by-5 nine-slice image and 7-by-4 height arrows.
        assertSize(LocatorBarImages.BACKGROUND, 12, 5);
        assertSize("textures/ui/locator_arrow_up", 7, 4);
        assertSize("textures/ui/locator_arrow_down", 7, 4);
    }

    private static void assertSize(final String texture, final int width, final int height) throws Exception {
        final byte[] bytes = LocatorBarImages.builtin(Identifier.parse(JsonUiProgram.textureId(texture)));
        assertNotNull(bytes, texture);
        final var image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(width, image.getWidth(), texture);
        assertEquals(height, image.getHeight(), texture);
    }
}

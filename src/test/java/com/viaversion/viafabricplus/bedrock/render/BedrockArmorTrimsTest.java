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

package com.viaversion.viafabricplus.bedrock.render;

import java.awt.image.BufferedImage;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

final class BedrockArmorTrimsTest {

    @Test
    void recolorsKeyedPatternPixelsAndCopiesEveryVisiblePixelOverTheArmor() {
        final BufferedImage base = image(0xFF101010, 0xFF202020, 0xFF303030, 0x00000000);
        final BufferedImage pattern = image(0xFF808080, 0x00808080, 0xFF123456, 0x80808080);
        final BufferedImage keys = image(0xFF808080, 0xFF909090);
        final BufferedImage palette = image(0xFFE3D4C4, 0xFFFFFFFF);

        final BufferedImage result = BedrockArmorTrims.compose(base, pattern, keys, palette);
        assertEquals(0xFFE3D4C4, result.getRGB(0, 0));
        assertEquals(0xFF202020, result.getRGB(1, 0));
        assertEquals(0xFF123456, result.getRGB(2, 0));
        // Partial alpha is not a key entry, so the pattern pixel replaces the armor unchanged.
        assertEquals(0x80808080, result.getRGB(3, 0));
    }

    @Test
    void mismatchedPalettesOrLayerSizesLeaveTheArmorUntrimmed() {
        final BufferedImage base = image(0xFF101010, 0xFF202020);
        assertNull(BedrockArmorTrims.compose(base, image(0xFF808080, 0xFF808080), image(0xFF808080), image(1, 2)));
        assertNull(BedrockArmorTrims.compose(base, image(0xFF808080), image(0xFF808080), image(0xFFFFFFFF)));
    }

    @Test
    void selectsTheLeggingsPatternAndDarkerPaletteByNativePath() {
        final CompoundTag trim = new CompoundTag();
        trim.putString("Material", "iron");
        trim.putString("Pattern", "coast");
        final CompoundTag userData = new CompoundTag();
        userData.put("Trim", trim);

        final var read = BedrockArmorTrims.read(userData);
        assertEquals(new BedrockArmorTrims.Trim("coast", "iron"), read);
        assertEquals(new BedrockArmorTrims.Layers("textures/models/armor/iron_2", "textures/trims/coast_leggings",
                        "textures/trims/color_palettes/iron_darker", "textures/trims/color_palettes/trim_palette"),
                BedrockArmorTrims.layers("textures/models/armor/iron_2", read, true, true));
        assertEquals("textures/trims/coast", BedrockArmorTrims.layers("base", read, false, false).pattern());

        trim.remove("Pattern");
        assertNull(BedrockArmorTrims.read(userData));
    }

    private static BufferedImage image(final int... pixels) {
        final BufferedImage image = new BufferedImage(pixels.length, 1, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < pixels.length; x++) image.setRGB(x, 0, pixels[x]);
        return image;
    }

}

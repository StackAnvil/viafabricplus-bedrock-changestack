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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

final class BedrockPlayerImagesTest {

    @Test
    void removedProfilePictureNoLongerSelectsThePreviousImage() {
        final var graphics = mock(GuiGraphicsExtractor.class);
        final var minecraft = mock(Minecraft.class);
        try (var client = mockStatic(Minecraft.class); var images = mockStatic(BedrockImageCache.class)) {
            client.when(Minecraft::getInstance).thenReturn(minecraft);
            images.when(() -> BedrockImageCache.drawRemote(eq(graphics), anyString(), eq(4), eq(6), eq(16), eq(16))).thenReturn(true);
            BedrockPlayerImages.remember("42", "old");
            BedrockPlayerImages.remember("42", null);
            BedrockPlayerImages.draw(graphics, "42", 4, 6, 16);
            images.verify(() -> BedrockImageCache.drawRemote(graphics, "old", 4, 6, 16, 16));
            BedrockPlayerImages.remember("42", "");
            BedrockPlayerImages.draw(graphics, "42", 4, 6, 16);
            images.verify(() -> BedrockImageCache.drawRemote(graphics, "", 4, 6, 16, 16));
        }
    }
}

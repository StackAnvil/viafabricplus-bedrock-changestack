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

package com.viaversion.viafabricplus.bedrock.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BedrockPausePreviewTest {
    @Test
    void narrowMenusKeepTheirButtonsFreeOfTheDraggableModel() {
        assertNull(BedrockPausePreview.layout(320, 240));
        assertNull(BedrockPausePreview.layout(480, 140));
        for (final int width : new int[]{364, 427, 640}) {
            final var model = BedrockPausePreview.layout(width, 240);
            assertNotNull(model);
            assertTrue(model.left() > width / 2 + 102);
            assertTrue(model.left() + model.width() <= width);
            assertTrue(model.top() - 13 > 24);
            assertTrue(model.top() + model.height() <= 240);
        }
    }
}

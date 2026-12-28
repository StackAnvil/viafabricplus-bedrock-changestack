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

package com.viaversion.viafabricplus.bedrock.camera;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class BedrockCameraItemTest {
    @Test
    void releaseOpensTheShutterAndSlidesThePhotoOffScreen() {
        final var camera = new BedrockCameraItem();
        camera.advance(true, true, 0);
        assertEquals(0.08F, camera.advance(true, true, 500_000_000L).bars());
        assertEquals(0.5F, camera.advance(true, false, 600_000_000L).bars());
        assertEquals(1F, camera.advance(true, false, 900_000_000L).photo());
        assertEquals(0.666F, camera.advance(true, false, 1_600_000_000L).photo(), 0.001F);
        assertEquals(BedrockCameraItem.Frame.EMPTY, camera.advance(true, false, 1_800_000_000L));
    }

    @Test
    void switchingAwayWhileAimingDoesNotTriggerAShutterWhenReequipped() {
        final var camera = new BedrockCameraItem();
        camera.advance(true, true, 0);
        camera.advance(false, false, 500_000_000L);
        assertEquals(BedrockCameraItem.Frame.EMPTY, camera.advance(true, false, 600_000_000L));
    }
}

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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import net.pistonmaster.stackanvil.jsonui.NativeUiImageRegions;
import net.pistonmaster.stackanvil.jsonui.NativeUiLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class NativeUiPanoramaTest {
    @Test
    void wideImageStartsCenteredAndConsumesEachOffsetOnce() {
        final var node = NativeUiScene.parse("""
            {"format":2,"root":{"type":"custom","renderer":"panorama_renderer","texture":"textures/ui/ribbon",
             "panorama_texture":"textures/ui/ribbon","property_bag":{"#uv_offset_x":24}}}
            """, Set.of()).root();
        final var view = new NativeUiLayout.Rect(0, 0, 128, 32);
        final var panorama = new NativeUiPanorama();
        final var expected = new NativeUiImageRegions.Source(88, 0, 128, 32);
        assertEquals(expected, panorama.source(node, view, 256, 32));
        assertEquals(expected, panorama.source(node, view, 256, 32));

        final var bindings = node.get("property_bag").getAsJsonObject();
        bindings.addProperty("#uv_offset_x", 160);
        assertEquals(128, panorama.source(node, view, 256, 32).u());
        bindings.addProperty("#uv_offset_x", -160);
        assertEquals(0, panorama.source(node, view, 256, 32).u());
    }

    @Test
    void dragMovesOnceWhileReleaseCarriesMomentumAndReversesDirection() {
        final var node = NativeUiScene.parse("""
            {"format":2,"root":{"type":"custom","renderer":"panorama_renderer","texture":"textures/ui/ribbon",
             "panorama_texture":"textures/ui/ribbon","property_bag":{"#gesture_mouse_delta_x":2}}}
            """, Set.of()).root();
        final var view = new NativeUiLayout.Rect(0, 0, 128, 32);
        final var panorama = new NativeUiPanorama();
        assertEquals(34, panorama.source(node, view, 256, 32).u());
        assertEquals(34, panorama.source(node, view, 256, 32).u());
        final var bindings = node.get("property_bag").getAsJsonObject();
        bindings.addProperty("#scroll_button_release", true);
        assertEquals(32.195F, panorama.source(node, view, 256, 32).u(), 0.001F);
        bindings.addProperty("#gesture_mouse_delta_x", -1);
        assertEquals(33.195F, panorama.source(node, view, 256, 32).u(), 0.001F);
    }
}

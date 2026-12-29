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

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

final class NativeUiQrCodesTest {
    @Test
    void boundTextProducesAnUnpaddedCodeWithAuthoredModuleColors() {
        final var node = NativeUiScene.parse("""
            {"format":2,"root":{"type":"custom","renderer":"qr_code_renderer",
             "property_bag":{"#qr_code_content":"STACKANVIL"},
             "foreground_color":[0.5,0,0,0],"background_color":[1,1,0]}}
            """, Set.of()).root();
        final var code = NativeUiQrCodes.read(node);
        assertEquals(0xFF7F0000, code.foreground());
        assertEquals(0xFFFFFF00, code.background());
        final var matrix = code.encode();
        assertEquals(21, matrix.size);
        // Center row sampled from the 1.26.70.3 server form with this text, without a quiet zone.
        final StringBuilder row = new StringBuilder();
        for (int x = 0; x < matrix.size; x++) row.append(matrix.getModule(x, 10) ? '1' : '0');
        assertEquals("011110101011111110010", row.toString());

        final var bag = node.get("property_bag").getAsJsonObject();
        bag.addProperty("#qr_code_content", "");
        assertNull(NativeUiQrCodes.read(node));
        bag.addProperty("#qr_code_content", "x".repeat(3000));
        assertNull(NativeUiQrCodes.read(node).encode());
    }
}

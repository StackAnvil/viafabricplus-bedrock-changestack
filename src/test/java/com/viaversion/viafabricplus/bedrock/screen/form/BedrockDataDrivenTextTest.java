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

package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.form.BedrockDataDrivenText.Face;
import com.viaversion.viafabricplus.bedrock.screen.form.BedrockDataDrivenText.Formatted;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport;
import java.util.List;
import net.minecraft.client.gui.Font;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class BedrockDataDrivenTextTest {
    @Test
    void aLineBreakBeforeAColorSpanKeepsTheSpanLeadingSpace() throws Exception {
        // Widths come from the OreUI shaper, or from this Java font stand-in where the shaping library is missing.
        final Font font = mock(Font.class);
        when(font.width(anyString())).thenAnswer(call -> ((String) call.getArgument(0)).length() * 6);
        final var lineHeight = Font.class.getDeclaredField("lineHeight");
        lineHeight.setAccessible(true);
        lineHeight.setInt(font, 9);
        final ViaFabricPlusBedrock addon = mock(ViaFabricPlusBedrock.class, RETURNS_DEEP_STUBS);
        try (final var viewport = mockStatic(NativeUiViewport.class);
             final var entrypoint = mockStatic(ViaFabricPlusBedrock.class)) {
            viewport.when(NativeUiViewport::current).thenReturn(new NativeUiViewport(640, 348, 2, 1));
            entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(addon);
            final var text = new BedrockDataDrivenText(font);
            final Formatted body = BedrockDataDrivenText.format("Body text with §aGreen§r and §cRed§r codes.");
            // Native draws the second line as " codes.": the space opens the uncolored span after "Red".
            assertEquals(List.of("Body text with Green and Red", " codes."),
                text.wrap(Face.BODY, body, text.width(Face.BODY, "Body text with Green and Red") + .5F).stream()
                    .map(Formatted::text).toList());
            // A space inside one span is still dropped at the break.
            assertEquals(List.of("Body text with Green and", "Red"),
                text.wrap(Face.BODY, Formatted.plain("Body text with Green and Red"),
                    text.width(Face.BODY, "Body text with Green and") + .5F).stream().map(Formatted::text).toList());
        }
    }
}

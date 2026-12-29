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

import net.minecraft.world.level.block.state.properties.StructureMode;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.ANIMATION_MODE;
import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.ANIMATION_TIME;
import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.KEEP_STRUCTURE_VOID;
import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.REDSTONE_SAVE_MODE;
import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.REMOVE_BLOCKS;
import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.WATERLOG_BLOCKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeStructureEditorControlsTest {

    @Test
    void eachModeShowsTheNativeEditorSettings() {
        assertEquals(EnumSet.of(REMOVE_BLOCKS, REDSTONE_SAVE_MODE), NativeStructureEditorControls.shownIn(StructureMode.SAVE));
        assertEquals(EnumSet.of(REMOVE_BLOCKS, WATERLOG_BLOCKS, KEEP_STRUCTURE_VOID, ANIMATION_MODE, ANIMATION_TIME), NativeStructureEditorControls.shownIn(StructureMode.LOAD));
        assertTrue(NativeStructureEditorControls.shownIn(StructureMode.CORNER).isEmpty());
        assertTrue(NativeStructureEditorControls.shownIn(StructureMode.DATA).isEmpty());
    }

    @Test
    void animationTimeAcceptsOnlyNonNegativeSeconds() {
        assertEquals(2.5F, NativeStructureEditorControls.animationSeconds("2.5"));
        assertNull(NativeStructureEditorControls.animationSeconds("-1"));
        assertNull(NativeStructureEditorControls.animationSeconds("NaN"));
        assertNull(NativeStructureEditorControls.animationSeconds("abc"));
    }
}

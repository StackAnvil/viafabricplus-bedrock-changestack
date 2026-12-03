/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen;

import net.minecraft.world.level.block.state.properties.StructureMode;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.ANIMATION_MODE;
import static com.viaversion.viafabricplus.bedrock.screen.NativeStructureEditorControls.ANIMATION_TIME;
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
        assertEquals(EnumSet.of(REMOVE_BLOCKS, WATERLOG_BLOCKS, ANIMATION_MODE, ANIMATION_TIME), NativeStructureEditorControls.shownIn(StructureMode.LOAD));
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

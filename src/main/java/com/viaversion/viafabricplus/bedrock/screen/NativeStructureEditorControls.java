/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen;

import net.minecraft.world.level.block.state.properties.StructureMode;

import java.util.EnumSet;
import java.util.Set;

/**
 * The native structure editor settings that Java's screen lacks, and the modes that show them. The 1.26.60.5
 * {@code structure_editor} screen shows remove blocks and the redstone save mode in Save mode, and remove blocks, waterlog
 * blocks, the animation mode and the animation time in Load mode. The native block entity saves no waterlog value, and the
 * native editor shows that toggle off each time it opens. Java shows Bedrock's 3D Export mode as Save, which keeps remove
 * blocks visible there as native's export panel does. Native defines an include players toggle but shows it in no mode.
 */
public enum NativeStructureEditorControls {
    REMOVE_BLOCKS, REDSTONE_SAVE_MODE, WATERLOG_BLOCKS, ANIMATION_MODE, ANIMATION_TIME;

    public static Set<NativeStructureEditorControls> shownIn(final StructureMode mode) {
        return switch (mode) {
            case SAVE -> EnumSet.of(REMOVE_BLOCKS, REDSTONE_SAVE_MODE);
            case LOAD -> EnumSet.of(REMOVE_BLOCKS, WATERLOG_BLOCKS, ANIMATION_MODE, ANIMATION_TIME);
            case CORNER, DATA -> EnumSet.noneOf(NativeStructureEditorControls.class);
        };
    }

    /** Parses the animation time box, which like native's number field accepts only non-negative seconds. */
    public static Float animationSeconds(final String text) {
        try {
            final float seconds = Float.parseFloat(text);
            return Float.isFinite(seconds) && seconds >= 0F ? seconds : null;
        } catch (final NumberFormatException invalid) {
            return null;
        }
    }
}

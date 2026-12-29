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

import java.util.EnumSet;
import java.util.Set;

/**
 * The native structure editor settings that Java's screen lacks, and the modes that show them. The 1.26.70.3
 * {@code structure_editor} screen shows remove blocks and the redstone save mode in Save mode, and remove blocks, waterlog
 * blocks, keep structure void, animation mode and animation time in Load mode. The native block entity saves no waterlog value, and the
 * native editor shows that toggle off each time it opens. Java shows Bedrock's 3D Export mode as Save, which keeps remove
 * blocks visible there as native's export panel does. Native defines an include players toggle but shows it in no mode.
 */
public enum NativeStructureEditorControls {
    REMOVE_BLOCKS, REDSTONE_SAVE_MODE, WATERLOG_BLOCKS, KEEP_STRUCTURE_VOID, ANIMATION_MODE, ANIMATION_TIME;

    public static Set<NativeStructureEditorControls> shownIn(final StructureMode mode) {
        return switch (mode) {
            case SAVE -> EnumSet.of(REMOVE_BLOCKS, REDSTONE_SAVE_MODE);
            case LOAD -> EnumSet.of(REMOVE_BLOCKS, WATERLOG_BLOCKS, KEEP_STRUCTURE_VOID, ANIMATION_MODE, ANIMATION_TIME);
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

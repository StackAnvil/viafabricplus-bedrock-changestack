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

package com.viaversion.viafabricplus.bedrock.movement;

/**
 * Native StopGlidingIntentSystem (1.26.60.5, 0x14b3533b0) ends a glide before the frame's travel, so that frame
 * already moves with air or water physics.
 */
public final class BedrockGlideStop {
    private BedrockGlideStop() {
    }

    /**
     * A jump press stops a glide only when the glide counter exceeds 10. Java's fall-flying ticks count the frames
     * since the start frame, so native ignores a press up to the tenth frame after StartGliding, and Java's
     * press-edge check keeps a held jump from stopping it later.
     */
    public static boolean stopsOnJumpPress(final int fallFlyingTicks) {
        return fallFlyingTicks > 10;
    }
}

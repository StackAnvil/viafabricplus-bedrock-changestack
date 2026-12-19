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

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Native FinalizeMove callback 0x145dd9980 ground membership and collision axes. */
public final class BedrockGroundState {
    private static final float CONTACT = 0x1.0p-23F;

    private BedrockGroundState() {
    }

    public static boolean applies(final LocalPlayer player) {
        // FinalizeMove owns ground membership independently of the travel medium.
        return BedrockInputPermissions.isBedrockConnection() && !player.isPassenger()
                && PhysicalReplayContext.camera(Minecraft.getInstance().getCameraEntity()) == player;
    }

    /**
     * A vertical contact sets ground only when moving down. Without one, an exactly zero
     * request keeps the previous state, including negative zero. Any other request clears it.
     */
    public static boolean ground(final boolean previous, final float requestedY, final float resolvedY) {
        if (contact(requestedY, resolvedY)) {
            return requestedY < 0F;
        }
        return requestedY == 0F && previous;
    }

    /** An axis collides when collision changed its request by more than 2^-23, as FinalizeMove compares each axis. */
    public static boolean contact(final float requested, final float resolved) {
        return Math.abs(requested - resolved) > CONTACT;
    }
}

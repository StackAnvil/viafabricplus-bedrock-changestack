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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.NativeBundleResult;

import java.io.IOException;

/** Bundle operation sounds share the selected native level-event resources and captions. */
public final class BedrockInventorySounds {
    private BedrockInventorySounds() {}

    public static void play(final NativeBundleResult.Sound sound) {
        final var player = Minecraft.getInstance().player;
        if (player == null || sound == NativeBundleResult.Sound.NONE) return;
        try {
            BedrockSoundPlayback.playLevel(BedrockServerResources.library(), sound.event(), center(player.getBoundingBox()));
        } catch (final IOException unavailable) {
            ViaFabricPlusBedrock.impl().logger().warn("Could not resolve Bedrock inventory sound", unavailable);
        }
    }

    static Vec3 center(final AABB box) {
        // Native position helper140ba2af0(mode1) selects the float AABB center.
        final float x = (float) box.minX, y = (float) box.minY, z = (float) box.minZ;
        return new Vec3(((float) box.maxX - x) * .5F + x, ((float) box.maxY - y) * .5F + y, ((float) box.maxZ - z) * .5F + z);
    }
}

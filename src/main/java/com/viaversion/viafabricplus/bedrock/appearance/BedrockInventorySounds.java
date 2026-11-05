/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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

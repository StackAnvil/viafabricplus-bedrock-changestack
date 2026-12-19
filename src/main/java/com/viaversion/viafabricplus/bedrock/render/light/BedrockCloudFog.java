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

package com.viaversion.viafabricplus.bedrock.render.light;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.jetbrains.annotations.Nullable;

/** Verified classic cloud fog scope for Bedrock 1.26.51.1. */
public final class BedrockCloudFog {
    private BedrockCloudFog() {
    }

    public static boolean active(final Minecraft minecraft) {
        final Dimension dimension = BedrockLightmapExtractor.lightingDimension(minecraft);
        if (dimension == null) return false;
        final var camera = minecraft.gameRenderer.mainCamera();
        final boolean obscured = camera.entity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
        return supported(dimension, minecraft.options.getCloudStatus(), camera.getFogType(),
            minecraft.level.getRainLevel(1F), minecraft.level.getThunderLevel(1F), obscured,
            minecraft.gui.hud.getBossOverlay().shouldCreateWorldFog(), minecraft.options.getEffectiveRenderDistance());
    }

    static boolean supported(final @Nullable Dimension dimension, final CloudStatus clouds, final FogType fluid,
                             final float rain, final float thunder, final boolean obscured,
                             final boolean bossFog, final int effectiveChunks) {
        // Native world captures establish D = effective terrain blocks above the low-range margin branches.
        return dimension == Dimension.OVERWORLD && clouds == CloudStatus.FANCY && fluid == FogType.NONE
            && rain <= 0F && thunder <= 0F && !obscured && !bossFog && effectiveChunks >= 5;
    }
}

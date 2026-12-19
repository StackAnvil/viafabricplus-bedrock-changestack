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

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** A render-thread snapshot of the native light-image builder inputs. */
public record BedrockLightmapParameters(
    Levels levels, Color skyColor, float skyFactor, float gammaFactor, float darknessPulse,
    float nightVision, boolean neutralSky, boolean end, float endFlash, float underwater
) {
    public static final int UNIFORM_SIZE = new Std140SizeCalculator()
        .putVec4().putVec4().putVec4().putVec4().putVec4()
        .putVec4().putVec4().get();

    public void write(final ByteBuffer buffer) {
        final Std140Builder builder = Std140Builder.intoBuffer(buffer);
        putColor(builder, this.skyColor);
        for (int index = 0; index < 16; index++) builder.putFloat(this.levels.at(index));
        builder.putFloat(this.skyFactor).putFloat(this.gammaFactor).putFloat(this.darknessPulse).putFloat(this.nightVision);
        builder.putFloat(this.neutralSky ? 1F : 0F).putFloat(this.end ? 1F : 0F).putFloat(this.endFlash).putFloat(this.underwater);
    }

    private static void putColor(final Std140Builder builder, final Color color) {
        builder.putFloat(color.red).putFloat(color.green).putFloat(color.blue).putFloat(color.alpha);
    }

    public record Color(float red, float green, float blue, float alpha) {
    }

    public static final class Levels {
        private final float[] values;

        public Levels(final float[] values) {
            if (values.length != 16) throw new IllegalArgumentException("Lightmap requires 16 brightness levels");
            this.values = values.clone();
        }

        public float at(final int level) {
            return this.values[level];
        }

        @Override
        public boolean equals(final Object other) {
            return other instanceof Levels levels && Arrays.equals(this.values, levels.values);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(this.values);
        }
    }
}

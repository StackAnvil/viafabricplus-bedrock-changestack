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

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Optional;

/** Bounded particle atlas decoding for PNG and true-color TGA resources. */
final class BedrockParticleTexture {
    private BedrockParticleTexture() {}

    static Optional<BufferedImage> read(final BedrockParticleEffect effect, final BedrockResourceLibrary resources) throws IOException {
        return effect.renderable() ? Optional.of(read(resources.particleTexture(effect.texture))) : Optional.empty();
    }

    static BufferedImage read(final byte[] bytes) throws IOException {
        try {
            return bytes != null && bytes.length >= 8 && ByteBuffer.wrap(bytes).getLong() == 0x89504E470D0A1A0AL
                    ? BedrockPersonaAnimations.image(bytes) : BedrockPersonaSources.tga(bytes);
        } catch (IOException invalid) {
            throw new IOException("The Bedrock particle texture is invalid", invalid);
        }
    }
}

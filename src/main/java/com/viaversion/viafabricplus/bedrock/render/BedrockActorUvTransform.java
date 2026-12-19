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

package com.viaversion.viafabricplus.bedrock.render;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Immutable native normalized-UV scale and offset for one submitted draw. */
public record BedrockActorUvTransform(float offsetU, float offsetV, float scaleU, float scaleV) {
    public static final BedrockActorUvTransform IDENTITY = new BedrockActorUvTransform(0F, 0F, 1F, 1F);

    public Matrix4f apply(final Matrix4fc texture) {
        return new Matrix4f().translation(this.offsetU, this.offsetV, 0F).scale(this.scaleU, this.scaleV, 1F).mul(texture);
    }
}

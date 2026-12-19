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

import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;

/** Composes a native bone in model coordinates, before the actor and camera transforms. */
final class BedrockBoneTransform {
    private BedrockBoneTransform() {
    }

    static Matrix4f compose(final Matrix4f parent, final ModelPart bone, final boolean entityRelative) {
        parent.translate(bone.x, bone.y, bone.z);
        if (entityRelative) {
            // Native preserves the translated origin, then clears the entire inherited basis.
            resetBasis(parent);
        }
        return parent.rotateZYX(bone.zRot, bone.yRot, bone.xRot)
                .scale(bone.xScale, bone.yScale, bone.zScale);
    }

    static Matrix4f resetBasis(final Matrix4f matrix) {
        return matrix.m00(1).m01(0).m02(0).m03(0)
                .m10(0).m11(1).m12(0).m13(0)
                .m20(0).m21(0).m22(1).m23(0);
    }
}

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

import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.junit.jupiter.api.Test;
import org.joml.Vector3f;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockEntityRendererTest {

    @Test
    void ignoresVanillaRenderStates() {
        final var context = new EntityRendererProvider.Context(
            null, null, null, null, null, null, null, null, null, null, null
        );
        final var renderer = new BedrockEntityRenderer(context);

        assertDoesNotThrow(() -> renderer.submit(new EntityRenderState(), null, null, null));
    }

    @Test
    void scalesGeometryAroundNativeActorOrigin() {
        for (float scale : new float[]{1F, 1.7F, 5F, 0F, -2F}) {
            final PoseStack poses = new PoseStack();
            poses.translate(12F, 34F, 56F);
            BedrockEntityRenderer.applyActorTransform(poses, 180F, scale);

            // BedrockGeometry places the native origin at Java model Y=24/16.
            final Vector3f origin = poses.last().pose().transformPosition(new Vector3f(0F, 1.5F, 0F));
            assertEquals(12F, origin.x, 0.00001F);
            assertEquals(34F, origin.y, 0.00001F);
            assertEquals(56F, origin.z, 0.00001F);

            final Vector3f vertex = poses.last().pose().transformPosition(new Vector3f(-1F, 0.5F, 1F));
            assertEquals(12F + scale, vertex.x, 0.00001F);
            assertEquals(34F + scale, vertex.y, 0.00001F);
            assertEquals(56F + scale, vertex.z, 0.00001F);
        }
    }

    @Test
    void multipliesAuthoredScriptScaleOntoTheEntityScale() {
        // Lifeboat's lobby sign is a one-block plane with scripts.scale 8; native draws it eight blocks tall.
        final PoseStack poses = new PoseStack();
        BedrockEntityRenderer.applyActorTransform(poses, 180F, 1.5F,
                new BedrockBoneAnimation.Vector(8F, 8F, 8F));
        final Vector3f origin = poses.last().pose().transformPosition(new Vector3f(0F, 1.5F, 0F));
        assertEquals(0F, origin.y, 0.00001F);
        // One block above the native origin in Java model space.
        final Vector3f top = poses.last().pose().transformPosition(new Vector3f(0F, 0.5F, 0F));
        assertEquals(12F, top.y, 0.00001F);
    }

}

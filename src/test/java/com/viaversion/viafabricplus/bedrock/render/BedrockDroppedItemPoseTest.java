/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockDroppedItemPoseTest {
    /** The model point of the icon center; the top edge sits 8 texels, or 0.5 model units, above it. */
    private static final Vector3f ICON_CENTER = new Vector3f(0F, 1.5F, 0F);
    private static final Vector3f ICON_TOP = new Vector3f(0F, 1F, 0F);

    @Test
    void flatIconSpansHalfABlockLikeNativeDroppedItems() {
        final PoseStack poses = new PoseStack();
        BedrockWorldActorRenderer.poseItemCopy(poses, 0F, 0F, false, 0, true);
        assertEquals(0F, world(poses, ICON_CENTER).y(), 1.0E-6F);
        assertEquals(.25F, world(poses, ICON_TOP).y(), 1.0E-6F);
    }

    @Test
    void stackCopiesSpreadByTheNativeOffsetWhateverTheItemSize() {
        final Vector3f flat = copyOffset(false);
        assertNotEquals(0F, flat.length());
        assertEquals(copyOffset(true).x(), flat.x(), 1.0E-6F);
        assertEquals(copyOffset(true).y(), flat.y(), 1.0E-6F);
        assertEquals(copyOffset(true).z(), flat.z(), 1.0E-6F);
        assertTrue(Math.abs(flat.x()) <= .2F && Math.abs(flat.y()) <= .2F && Math.abs(flat.z()) <= .2F);
    }

    private static Vector3f copyOffset(final boolean block) {
        final PoseStack first = new PoseStack();
        BedrockWorldActorRenderer.poseItemCopy(first, 0F, 0F, block, 0, false);
        final PoseStack second = new PoseStack();
        BedrockWorldActorRenderer.poseItemCopy(second, 0F, 0F, block, 1, false);
        return world(second, new Vector3f()).sub(world(first, new Vector3f()));
    }

    private static Vector3f world(final PoseStack poses, final Vector3f point) {
        return poses.last().pose().transformPosition(point, new Vector3f());
    }
}

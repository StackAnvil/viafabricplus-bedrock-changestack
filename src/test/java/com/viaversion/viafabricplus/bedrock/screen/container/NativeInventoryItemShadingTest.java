/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class NativeInventoryItemShadingTest {
    @Test
    void blockFacesInTheGuiViewGetNativeUiShades() {
        final var rotation = new Vector3f(30, 225, 0);
        assertEquals(1F, shade(rotation, 0, 1, 0), 1E-4F);
        assertEquals(186 / 255F, shade(rotation, 1, 0, 0), 1E-4F);
        assertEquals(127 / 255F, shade(rotation, 0, 0, -1), 1E-4F);
    }

    @Test
    void facesKeepNativeShadesUnderAnotherGuiRotation() {
        final var rotation = new Vector3f(30, 135, 0);
        assertEquals(1F, shade(rotation, 0, 1, 0), 1E-4F);
        assertEquals(186 / 255F, shade(rotation, -1, 0, 0), 1E-4F);
        assertEquals(127 / 255F, shade(rotation, 0, 0, 1), 1E-4F);
    }

    @Test
    void dedicatedBlockShapesGetNativeBlockFaceShades() {
        final var rotation = new Vector3f(30, 45, 0);
        assertEquals(1F, shade(rotation, true, 0, 1, 0), 1E-4F);
        assertEquals(.6F, shade(rotation, true, -1, 0, 0), 1E-4F);
        assertEquals(.8F, shade(rotation, true, 0, 0, 1), 1E-4F);
    }

    @Test
    void frontLitItemsStayUnshadedOnEveryFaceTowardTheViewer() {
        // The native shield pose shows its front and two thin edges; all draw at full brightness like ui_shield.
        for (final Vector3f normal : new Vector3f[]{new Vector3f(0, 0, 1), new Vector3f(.5F, -.433F, .75F), new Vector3f(-.866F, .25F, .433F)}) {
            final float dot = NativeInventoryItemShading.UNLIT.dot(normal);
            assertEquals(1F, Math.min(1F, .4F + .6F * (Math.max(0F, dot) + Math.max(0F, -dot))), 1E-6F);
        }
    }

    /** Java's item shader for one model face, with the atlas's Y flip applied to the rotated normal. */
    private static float shade(final Vector3f rotation, final float x, final float y, final float z) {
        return shade(rotation, false, x, y, z);
    }

    private static float shade(final Vector3f rotation, final boolean blockShades, final float x, final float y, final float z) {
        final var light = NativeInventoryItemShading.light(rotation, blockShades);
        final var normal = new Quaternionf().rotationXYZ((float) Math.toRadians(rotation.x), (float) Math.toRadians(rotation.y),
                (float) Math.toRadians(rotation.z)).transform(new Vector3f(x, y, z)).mul(1F, -1F, 1F);
        final float dot = light.dot(normal);
        return Math.min(1F, .4F + .6F * (Math.max(0F, dot) + Math.max(0F, -dot)));
    }
}

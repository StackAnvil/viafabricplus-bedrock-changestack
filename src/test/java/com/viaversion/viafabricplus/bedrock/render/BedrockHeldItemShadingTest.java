/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BedrockHeldItemShadingTest {
    @Test
    void heldFlatItemsInEitherHandAndViewUseTheNativeActorShading() {
        for (final var context : new ItemDisplayContext[]{ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}) {
            assertEquals(TextureAtlas.LOCATION_ITEMS, BedrockHeldItemShading.nativeAtlas(Sheets.cutoutItemSheet(), context));
        }
    }

    @Test
    void inventoryGroundAndUnportedHeldMaterialsKeepTheJavaItemShading() {
        assertNull(BedrockHeldItemShading.nativeAtlas(Sheets.cutoutItemSheet(), ItemDisplayContext.GUI));
        assertNull(BedrockHeldItemShading.nativeAtlas(Sheets.cutoutItemSheet(), ItemDisplayContext.GROUND));
        assertNull(BedrockHeldItemShading.nativeAtlas(Sheets.cutoutItemSheet(), ItemDisplayContext.FIXED));
        assertNull(BedrockHeldItemShading.nativeAtlas(Sheets.translucentItemSheet(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND));
        assertNull(BedrockHeldItemShading.nativeAtlas(Sheets.cutoutBlockItemSheet(), ItemDisplayContext.FIRST_PERSON_RIGHT_HAND));
    }

    @Test
    void heldGlintScrollsOverTheItemsOwnIconInsteadOfTheWholeAtlas() {
        // A 16 px icon at (64, 128) of a 1024 px atlas.
        final var transform = BedrockHeldItemShading.iconUv(.0625F, .125F, .078125F, .140625F).apply(new Matrix4f());
        assertIcon(transform, .0625F, .125F, 0F, 0F);
        assertIcon(transform, .078125F, .140625F, 1F, 1F);
        assertIcon(transform, .0703125F, .1328125F, .5F, .5F);
    }

    private static void assertIcon(final Matrix4f transform, final float u, final float v, final float iconU, final float iconV) {
        final Vector3f icon = transform.transformPosition(new Vector3f(u, v, 0F), new Vector3f());
        assertEquals(iconU, icon.x(), 1.0E-5F);
        assertEquals(iconV, icon.y(), 1.0E-5F);
    }
}

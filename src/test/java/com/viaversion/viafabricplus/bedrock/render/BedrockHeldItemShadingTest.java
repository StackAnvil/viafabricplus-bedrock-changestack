/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.item.ItemDisplayContext;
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
}

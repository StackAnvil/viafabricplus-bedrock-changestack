/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.Test;

class BedrockJavaHeldItemModelTest {
    private static final Identifier SHIELD = Identifier.withDefaultNamespace("shield");
    private static final Identifier CONVERTED = Identifier.fromNamespaceAndPath("viabedrock", "attachables/minecraft/shield");

    @Test
    void javaHandShowsTheVanillaItemModelInsteadOfTheUnplacedNativeGeometry() {
        for (final var context : new ItemDisplayContext[] {ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND}) {
            assertEquals(SHIELD, BedrockJavaHeldItemModel.select(CONVERTED, SHIELD, SHIELD, context));
        }
    }

    @Test
    void slotsAndNativeActorArmsKeepTheConvertedModel() {
        for (final var context : new ItemDisplayContext[] {ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}) {
            assertEquals(CONVERTED, BedrockJavaHeldItemModel.select(CONVERTED, SHIELD, SHIELD, context));
        }
    }

    @Test
    void itemsDrawnAsAnotherJavaItemKeepTheirConvertedModel() {
        final Identifier wings = Identifier.fromNamespaceAndPath("viabedrock", "attachables/hive/angel_wings");
        final Identifier paper = Identifier.withDefaultNamespace("paper");
        assertEquals(wings, BedrockJavaHeldItemModel.select(wings, paper, paper, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND));
    }
}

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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.Test;

class BedrockJavaHeldItemModelTest {
    private static final Identifier SHIELD = Identifier.withDefaultNamespace("shield");
    private static final Identifier CONVERTED = Identifier.fromNamespaceAndPath("viabedrock", "attachables/minecraft/shield");

    @Test
    void javaHandShowsTheVanillaItemModelInsteadOfTheUnplacedNativeGeometry() {
        for (final var context : new ItemDisplayContext[] {ItemDisplayContext.FIRST_PERSON_LEFT_HAND, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND}) {
            assertEquals(SHIELD, BedrockJavaHeldItemModel.select(CONVERTED, SHIELD, SHIELD, context, List.of()));
        }
    }

    @Test
    void slotsAndNativeActorArmsKeepTheConvertedModel() {
        for (final var context : new ItemDisplayContext[] {ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}) {
            assertEquals(CONVERTED, BedrockJavaHeldItemModel.select(CONVERTED, SHIELD, SHIELD, context, List.of()));
        }
    }

    @Test
    void lateRegistryIconOnlyReplacesTheSlotAndKeepsBothHandFallbacks() {
        final var launcher = Identifier.fromNamespaceAndPath("viabedrock", "attachables/example/launcher");
        final var paper = Identifier.withDefaultNamespace("paper");
        final var icon = Identifier.fromNamespaceAndPath("viabedrock", "item_textures/snowball");
        final var data = List.of("default", icon.toString());
        assertEquals(icon, BedrockJavaHeldItemModel.select(launcher, paper, paper, ItemDisplayContext.GUI, data));
        for (final var context : List.of(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                ItemDisplayContext.GROUND, ItemDisplayContext.FIXED)) {
            assertEquals(launcher, BedrockJavaHeldItemModel.select(launcher, paper, paper, context, data));
        }
        for (final var invalid : List.of("minecraft:diamond", "viabedrock:item_textures/bad key")) {
            assertEquals(launcher, BedrockJavaHeldItemModel.select(launcher, paper, paper, ItemDisplayContext.GUI, List.of("default", invalid)));
        }
    }

    @Test
    void itemsDrawnAsAnotherJavaItemKeepTheirConvertedModel() {
        final Identifier wings = Identifier.fromNamespaceAndPath("viabedrock", "attachables/hive/angel_wings");
        final Identifier paper = Identifier.withDefaultNamespace("paper");
        assertEquals(wings, BedrockJavaHeldItemModel.select(wings, paper, paper, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, List.of()));
    }
}

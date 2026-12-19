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

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockFirstPersonItemRenderingTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (final var item : List.of(Items.BOW, Items.CROSSBOW, Items.ARROW, Items.FIREWORK_ROCKET, Items.FILLED_MAP)) {
            if (!item.builtInRegistryHolder().areComponentsBound()) item.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        }
    }

    @Test
    void distinguishesStandbyAndLoadedProjectileGeometriesWithoutRetainingTheOldCharge() {
        final var crossbow = new ItemStack(Items.CROSSBOW);
        assertEquals(0, BedrockFirstPersonItemRendering.animationFrame(crossbow, false, 0F));
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        assertEquals(4, BedrockFirstPersonItemRendering.animationFrame(crossbow, false, 0F));
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.FIREWORK_ROCKET))));
        assertEquals(5, BedrockFirstPersonItemRendering.animationFrame(crossbow, false, 0F));
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        assertEquals(0, BedrockFirstPersonItemRendering.animationFrame(crossbow, false, 0F));
    }

    @Test
    void selectsBowDrawFramesAndResetsWhenUseEnds() {
        final var bow = new ItemStack(Items.BOW);
        assertEquals(0, BedrockFirstPersonItemRendering.animationFrame(bow, false, 0F));
        assertEquals(1, BedrockFirstPersonItemRendering.animationFrame(bow, true, 0F));
        assertEquals(1, BedrockFirstPersonItemRendering.animationFrame(bow, true, 4.99F));
        assertEquals(2, BedrockFirstPersonItemRendering.animationFrame(bow, true, 5F));
        assertEquals(3, BedrockFirstPersonItemRendering.animationFrame(bow, true, 10F));
        assertEquals(3, BedrockFirstPersonItemRendering.animationFrame(bow, true, 20F));
        assertEquals(0, BedrockFirstPersonItemRendering.animationFrame(bow, false, 20F));
    }

    @Test
    void keepsDedicatedMapsAndUnverifiedChargingInTheJavaCameraAndHandPath() {
        final var map = new ItemStack(Items.FILLED_MAP);
        final var crossbow = new ItemStack(Items.CROSSBOW);
        assertTrue(BedrockFirstPersonItemRendering.usesJavaRenderer(map, ItemStack.EMPTY, ItemStack.EMPTY));
        assertTrue(BedrockFirstPersonItemRendering.usesJavaRenderer(crossbow, map, ItemStack.EMPTY));
        assertTrue(BedrockFirstPersonItemRendering.usesJavaRenderer(crossbow, ItemStack.EMPTY, crossbow));
        assertFalse(BedrockFirstPersonItemRendering.usesJavaRenderer(crossbow, ItemStack.EMPTY, ItemStack.EMPTY));
    }
}

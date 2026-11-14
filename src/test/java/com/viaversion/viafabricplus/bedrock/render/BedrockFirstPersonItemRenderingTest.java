/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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

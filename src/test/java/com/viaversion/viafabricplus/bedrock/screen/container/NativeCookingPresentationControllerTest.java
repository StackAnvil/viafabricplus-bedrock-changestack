/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.raphimc.viabedrock.api.model.NativeCookingMessage;
import net.raphimc.viabedrock.api.model.NativeCookingProgress;
import net.raphimc.viabedrock.api.resourcepack.ui.CookingUi;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.viaversion.viafabricplus.bedrock.screen.container.NativeCookingPresentationTest.message;
import static org.junit.jupiter.api.Assertions.*;

class NativeCookingPresentationControllerTest {
    @BeforeAll
    static void bootstrap() throws Exception { NativeCookingPresentationTest.bootstrap(); }

    @Test
    void snapshotsAndProgressStayWithTheirConnectionAndExactMenuLifetime() {
        final var controller = new NativeCookingPresentationController<Object, Object>();
        final var owner = new Object();
        final var menu = new Object();
        final var otherMenu = new Object();
        final var decoded = new AtomicInteger();
        final java.util.function.Function<com.viaversion.viaversion.api.minecraft.item.Item, ItemStack> decoder =
                item -> { decoded.incrementAndGet(); return new ItemStack(Items.IRON_INGOT, item.amount()); };
        final var first = message(CookingUi.Family.FURNACE, 1);
        controller.begin(owner);
        assertFalse(controller.accept(new Object(), menu, 5, first, decoder));
        assertFalse(controller.accept(owner, menu, 6, first, decoder));
        assertFalse(controller.accept(owner, null, 5, first, decoder));
        assertEquals(0, decoded.get());
        assertTrue(controller.accept(owner, menu, 5, first, decoder));
        final var presentation = controller.current(owner, menu, 5);
        assertNotNull(presentation);
        assertFalse(controller.accept(owner, menu, 5, first, decoder));
        assertFalse(controller.accept(owner, otherMenu, 5, first, decoder));
        assertEquals(1, decoded.get());
        assertTrue(controller.accept(owner, menu, 5, message(CookingUi.Family.FURNACE, 2), decoder));
        assertSame(presentation, controller.current(owner, menu, 5));
        final var progress = new NativeCookingProgress(5, 3, 2, 1, new CookingUi.Progress(1, 2, 3, 4));
        assertFalse(controller.progress(owner, menu, 5, new NativeCookingProgress(5, 3, 1, 1, progress.progress())));
        assertFalse(controller.progress(owner, otherMenu, 5, progress));
        assertTrue(controller.progress(owner, menu, 5, progress));
        assertFalse(controller.progress(owner, menu, 5, progress));
        assertEquals(2, presentation.message().updateSequence());
        controller.tick(owner, otherMenu, 5);
        assertNull(controller.current(owner, menu, 5));
        assertFalse(controller.accept(owner, otherMenu, 5, message(CookingUi.Family.FURNACE, 3), decoder));
        final var next = sequence(first, 4);
        assertTrue(controller.accept(owner, otherMenu, 5, next, decoder));
        assertNotSame(presentation, controller.current(owner, otherMenu, 5));
        assertFalse(controller.progress(owner, otherMenu, 5, progress));
        controller.clear(new Object());
        assertNotNull(controller.current(owner, otherMenu, 5));
        controller.clear(owner);
        assertNull(controller.current(owner, otherMenu, 5));
        final var nextOwner = new Object();
        controller.begin(nextOwner);
        assertTrue(controller.accept(nextOwner, otherMenu, 5, first, decoder));
    }

    @Test
    void invalidNewerItemConversionRetiresOldAuthorityWithoutAcceptingLateFrames() {
        final var controller = new NativeCookingPresentationController<Object, Object>();
        final var owner = new Object();
        final var menu = new Object();
        final var first = message(CookingUi.Family.FURNACE, 1);
        controller.begin(owner);
        assertTrue(controller.accept(owner, menu, 5, first, item -> new ItemStack(Items.IRON_INGOT, 3)));
        assertThrows(IllegalArgumentException.class, () -> controller.accept(owner, menu, 5,
                message(CookingUi.Family.FURNACE, 2), item -> ItemStack.EMPTY));
        assertNull(controller.current(owner, menu, 5));
        assertFalse(controller.accept(owner, menu, 5, message(CookingUi.Family.FURNACE, 3),
                item -> new ItemStack(Items.IRON_INGOT, 3)));
        assertThrows(IllegalStateException.class, () -> controller.accept(owner, menu, 5, sequence(first, 4),
                item -> { throw new IllegalStateException(); }));
        assertNull(controller.current(owner, menu, 5));
        assertFalse(controller.accept(owner, menu, 5, sequence(first, 4), item -> new ItemStack(Items.IRON_INGOT, 3)));
        assertTrue(controller.accept(owner, menu, 5, sequence(first, 5), item -> new ItemStack(Items.IRON_INGOT, 3)));
    }

    @Test
    void exactCookingFamiliesMatchActualJavaMenus() {
        final var player = org.mockito.Mockito.mock(net.minecraft.client.player.LocalPlayer.class);
        final var inventory = new net.minecraft.world.entity.player.Inventory(player, new net.minecraft.world.entity.EntityEquipment());
        final var level = org.mockito.Mockito.mock(net.minecraft.client.multiplayer.ClientLevel.class);
        org.mockito.Mockito.when(player.level()).thenReturn(level);
        org.mockito.Mockito.when(level.recipeAccess()).thenReturn(org.mockito.Mockito.mock(net.minecraft.world.item.crafting.RecipeAccess.class));
        for (final var family : CookingUi.Family.values()) {
            final net.minecraft.world.inventory.AbstractContainerMenu menu = switch (family) {
                case FURNACE -> new net.minecraft.world.inventory.FurnaceMenu(5, inventory);
                case BLAST_FURNACE -> new net.minecraft.world.inventory.BlastFurnaceMenu(5, inventory);
                case SMOKER -> new net.minecraft.world.inventory.SmokerMenu(5, inventory);
            };
            for (final var candidate : CookingUi.Family.values()) assertEquals(family == candidate, BedrockNativeCooking.matches(menu, candidate));
            assertFalse(BedrockNativeCooking.matches(new net.minecraft.world.inventory.HopperMenu(5, inventory), family));
        }
    }

    private static NativeCookingMessage sequence(final NativeCookingMessage source, final long sequence) {
        return new NativeCookingMessage(source.menuId(), sequence, source.updateSequence(), source.menuRevision(),
                source.inventoryRevision(), source.cursorRevision(), source.program(), source.snapshot(), source.recipeItems());
    }
}

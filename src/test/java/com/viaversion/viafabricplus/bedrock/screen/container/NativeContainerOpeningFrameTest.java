/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NativeContainerOpeningFrameTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        NativePlayerPresentationTest.bootstrap();
    }

    @Test
    void presentationSwapDrawsNoFrameWithoutTheLevel() throws Exception {
        final var game = mock(Minecraft.class);
        final var gui = mock(Gui.class);
        final var player = mock(LocalPlayer.class);
        final var menu = mock(AbstractContainerMenu.class);
        final var screen = mock(AbstractContainerScreen.class);
        when(screen.getMenu()).thenReturn(menu);
        set(Minecraft.class, game, "gui", gui);
        set(Minecraft.class, game, "player", player);
        set(Player.class, player, "containerMenu", menu);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            BedrockNativeContainers.replace(screen);
        }
        // Minecraft.setScreenAndShow renders a frame without the level, which showed black behind the opening scene.
        verify(game, never()).setScreenAndShow(any());
        verify(gui).setScreen(screen);
    }

    @Test
    void ordinaryWorkbenchStaysUndrawnOnlyForItsBoundedWait() {
        final var wait = new NativeWorkbenchWait<Object>(10);
        final Object first = new Object();
        assertTrue(wait.hides(first, 100));
        assertTrue(wait.hides(first, 109));
        assertFalse(wait.hides(first, 110), "A presentation that never arrives must restore the ordinary screen");
        final Object reopened = new Object();
        assertTrue(wait.hides(reopened, 111), "Another opening starts its own wait");
        assertFalse(wait.hides(reopened, 121));
    }

    private static void set(final Class<?> type, final Object owner, final String name, final Object value) throws Exception {
        final var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }
}

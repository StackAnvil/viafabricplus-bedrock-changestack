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

package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.MinecraftFixture;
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
        try (final var singleton = MinecraftFixture.use(game)) {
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

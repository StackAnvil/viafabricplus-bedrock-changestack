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

package com.viaversion.viafabricplus.bedrock.screen.form;

import com.mojang.blaze3d.platform.InputConstants;
import com.viaversion.viafabricplus.bedrock.MinecraftFixture;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.server.Bootstrap;
import net.raphimc.viabedrock.api.model.DataDrivenScreenMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.DataDrivenScreenUi;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BedrockDataDrivenScreenFrameTest {
    private record Lab(Minecraft game, ClientPacketListener listener, AtomicReference<Screen> shown) {}

    private static Lab lab() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var game = mock(Minecraft.class);
        final var gui = mock(Gui.class);
        final var field = Minecraft.class.getField("gui");
        field.setAccessible(true);
        field.set(game, gui);
        final var shown = new AtomicReference<Screen>();
        when(gui.screen()).thenAnswer(_ -> shown.get());
        doAnswer(call -> { shown.set(call.getArgument(0)); return null; }).when(gui).setScreen(any());
        final var listener = mock(ClientPacketListener.class);
        final var transport = mock(Connection.class);
        when(listener.getConnection()).thenReturn(transport);
        when(transport.isConnected()).thenReturn(true);
        when(game.getConnection()).thenReturn(listener);
        return new Lab(game, listener, shown);
    }

    @Test
    void openingAndServerCloseNeverDrawAFrameWithoutTheLevel() throws Exception {
        final Lab lab = lab();
        final var form = new DataDrivenScreenUi.Form("Rules", List.of(), null);
        try (final var singleton = MinecraftFixture.use(lab.game())) {
            BedrockDataDrivenScreens.accept(lab.listener(), new DataDrivenScreenMessage(4, 0, form));
            assertInstanceOf(BedrockDataDrivenScreen.class, lab.shown().get());
            BedrockDataDrivenScreens.accept(lab.listener(), new DataDrivenScreenMessage(4, 0, null));
            assertNull(lab.shown().get());
        }
        // Minecraft.setScreenAndShow draws one frame without the level, which flashed black behind the screen.
        verify(lab.game(), never()).setScreenAndShow(any());
        verify(lab.listener(), never()).send(any());
    }

    @Test
    void escapeAndEnterLeaveTheInputBeforeEscapeClosesTheForm() throws Exception {
        final Lab lab = lab();
        final var close = new DataDrivenScreenUi.Binding("minecraft", "custom_form_data_5", "closeButton.onClick");
        try (final var singleton = MinecraftFixture.use(lab.game())) {
            BedrockDataDrivenScreens.accept(lab.listener(), new DataDrivenScreenMessage(5, 0,
                new DataDrivenScreenUi.Form("Game Settings", List.of(), close)));
            final var screen = (BedrockDataDrivenScreen) lab.shown().get();
            for (final int key : List.of(InputConstants.KEY_ESCAPE, InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER)) {
                screen.setFocused(mock(EditBox.class));
                assertTrue(screen.keyPressed(new KeyEvent(key, 0, 0, false)));
                assertSame(screen, lab.shown().get());
                assertNull(screen.getFocused());
                verify(lab.listener(), never()).send(any());
            }
            assertTrue(screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0, false)));
            assertNull(lab.shown().get());
        }
    }

    @Test
    void escapePressesTheCloseButtonAndLeavesAScreenWithoutOneOpen() throws Exception {
        final Lab lab = lab();
        final var close = new DataDrivenScreenUi.Binding("minecraft", "custom_form_data_5", "closeButton.onClick");
        try (final var singleton = MinecraftFixture.use(lab.game())) {
            // A native message box has no Form.CloseButton and ignores Escape.
            BedrockDataDrivenScreens.accept(lab.listener(), new DataDrivenScreenMessage(4, 0,
                new DataDrivenScreenUi.Form("Delete Item", List.of(), null)));
            final var box = (BedrockDataDrivenScreen) lab.shown().get();
            box.onClose();
            assertSame(box, lab.shown().get());
            verify(lab.listener(), never()).send(any());

            BedrockDataDrivenScreens.accept(lab.listener(), new DataDrivenScreenMessage(4, 0, null));
            BedrockDataDrivenScreens.accept(lab.listener(), new DataDrivenScreenMessage(5, 0,
                new DataDrivenScreenUi.Form("Game Settings", List.of(), close)));
            final var custom = (BedrockDataDrivenScreen) lab.shown().get();
            custom.onClose();
            assertNull(lab.shown().get());
        }
        // Native Escape sends the close button's closeAction update before ClientCanceled, so the press goes to ViaBedrock.
        final var sent = ArgumentCaptor.forClass(ServerboundCustomClickActionPacket.class);
        verify(lab.listener()).send(sent.capture());
        final CompoundTag payload = (CompoundTag) sent.getValue().payload().orElseThrow();
        assertEquals(DataDrivenScreenMessage.PRESS, payload.getStringOr(DataDrivenScreenMessage.OPERATION, ""));
        assertEquals("closeButton.onClick", payload.getStringOr("path", ""));
    }
}

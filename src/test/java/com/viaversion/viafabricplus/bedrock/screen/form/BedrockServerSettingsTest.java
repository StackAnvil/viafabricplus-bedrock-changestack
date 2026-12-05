/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiController;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.server.Bootstrap;
import net.raphimc.viabedrock.api.model.ServerSettingsFormMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

final class BedrockServerSettingsTest {
    private static final String FORM = "{\"type\":\"custom_form\",\"title\":\"Realm Rules\",\"content\":[]}";

    @Test
    void settingsScreenRequestsOnceAndAnswersAnUnopenedFormAsClosed() throws Exception {
        final var screen = mock(Screen.class);
        try (final var fixture = new Fixture(); final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(fixture.game);
            BedrockServerSettings.open(screen);
            BedrockServerSettings.open(screen);
            assertEquals("viabedrock:server_settings", fixture.sent().getFirst().id().toString());
            assertNull(BedrockServerSettings.button(screen));

            BedrockServerSettings.accept(fixture.owner, new ServerSettingsFormMessage(0, 7, FORM));
            BedrockServerSettings.accept(fixture.owner, new ServerSettingsFormMessage(0, 8, FORM));
            while (!fixture.queue.isEmpty()) fixture.queue.removeFirst().run();
            assertEquals("Realm Rules", BedrockServerSettings.button(screen).getMessage().getString());

            BedrockServerSettings.close(screen);
            final var answers = fixture.sent();
            assertEquals(1, answers.size(), "one answer for the first form of this screen");
            assertEquals("viabedrock:server_settings/7", answers.getFirst().id().toString());
            assertTrue(((CompoundTag) answers.getFirst().payload().orElseThrow()).getBooleanOr("closed", false));
            assertNull(BedrockServerSettings.button(screen));
        } finally {
            BedrockServerSettings.close(screen);
        }
    }

    @Test
    void leavingTheSettingsFormSubmitsItsValuesOnceAndReturnsToTheSettingsScreen() throws Exception {
        final var settings = mock(Screen.class);
        final var state = mock(BedrockCustomFormState.class);
        final var values = new CompoundTag();
        values.putBoolean("0", true);
        when(state.scene()).thenReturn(mock(BedrockFormScene.class));
        when(state.response()).thenReturn(values);
        try (final var fixture = new Fixture(); final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(fixture.game);
            final var controller = BedrockFormController.serverSettings(fixture.owner, 7, state, settings);
            assertEquals(NativeUiController.Activation.REPLACED, controller.dismiss());
            assertEquals(NativeUiController.Activation.REPLACED, controller.dismiss());
            verify(fixture.game.gui, times(2)).setScreen(settings);
            // Minecraft.setScreenAndShow draws one frame without the level, which flashed black behind the settings screen.
            verify(fixture.game, never()).setScreenAndShow(any());
            final var answers = fixture.sent();
            assertEquals(1, answers.size());
            assertEquals("viabedrock:server_settings/7", answers.getFirst().id().toString());
            assertEquals(values, answers.getFirst().payload().orElseThrow());
        }
    }

    private static final class Fixture implements AutoCloseable {
        final Minecraft game = mock(Minecraft.class);
        final ClientPacketListener owner = mock(ClientPacketListener.class);
        final ArrayDeque<Runnable> queue = new ArrayDeque<>();

        Fixture() throws Exception {
            SharedConstants.tryDetectVersion();
            Bootstrap.bootStrap();
            final var gui = Minecraft.class.getDeclaredField("gui");
            gui.setAccessible(true);
            gui.set(this.game, mock(Gui.class));
            this.game.level = mock(ClientLevel.class);
            final var transport = mock(Connection.class);
            when(transport.isConnected()).thenReturn(true);
            when(this.owner.getConnection()).thenReturn(transport);
            when(this.game.getConnection()).thenReturn(this.owner);
            doAnswer(call -> { this.queue.add(call.getArgument(0)); return null; }).when(this.game).execute(any(Runnable.class));
            final var active = BedrockInputPermissions.class.getDeclaredField("active");
            active.setAccessible(true);
            active.setBoolean(null, true);
        }

        @Override
        public void close() {
            BedrockInputPermissions.clear();
        }

        List<ServerboundCustomClickActionPacket> sent() {
            final var packets = ArgumentCaptor.forClass(ServerboundCustomClickActionPacket.class);
            verify(this.owner, atLeast(0)).send(packets.capture());
            clearInvocations(this.owner);
            return packets.getAllValues();
        }
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiSceneScreen;

import java.util.ArrayDeque;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.server.Bootstrap;
import net.raphimc.viabedrock.api.model.NativeFormMessage;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

final class BedrockNativeFormsTest {
    @Test
    void reconfigurationDropsQueuedFormsAndResponsesOnTheSameConnectedTransport() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var game = mock(Minecraft.class);
        final var transport = mock(Connection.class);
        final var oldSession = mock(ClientPacketListener.class);
        final var newSession = mock(ClientPacketListener.class);
        when(transport.isConnected()).thenReturn(true);
        when(oldSession.getConnection()).thenReturn(transport);
        when(newSession.getConnection()).thenReturn(transport);
        when(game.getConnection()).thenReturn(oldSession);
        final var queue = new ArrayDeque<Runnable>();
        doAnswer(call -> { queue.add(call.getArgument(0)); return null; })
                .when(game).execute(any(Runnable.class));
        final var message = new NativeFormMessage(7, """
                {"format":1,"root":{"type":"panel","size":[100,100]},"fallback":{"buttons":[]}}
                """);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            BedrockNativeForms.accept(oldSession, message);
            queue.removeFirst().run();
            verify(game).setScreenAndShow(any(NativeUiSceneScreen.class));
            clearInvocations(game);
            BedrockNativeForms.accept(oldSession, message);
            BedrockNativeForms.acceptCustom(oldSession, new NativeFormMessage(7, "{}"));
            when(game.getConnection()).thenReturn(newSession);
            while (!queue.isEmpty()) queue.removeFirst().run();
            verify(game, never()).setScreenAndShow(any());
            assertFalse(BedrockNativeForms.current(oldSession));
            assertTrue(BedrockNativeForms.current(newSession));
            BedrockNativeForms.respond(oldSession, 7, 0);
            BedrockNativeForms.fallback(oldSession, 7);
            verify(oldSession, never()).send(any());
            verify(newSession, never()).send(any());
            BedrockNativeForms.respond(newSession, 7, 1);
            final var response = ArgumentCaptor.forClass(ServerboundCustomClickActionPacket.class);
            verify(newSession).send(response.capture());
            assertEquals(1, ((net.minecraft.nbt.CompoundTag)
                    response.getValue().payload().orElseThrow()).getIntOr("button_id", -1));
        }
    }
}

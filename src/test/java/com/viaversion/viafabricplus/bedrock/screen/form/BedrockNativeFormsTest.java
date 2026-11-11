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
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import com.viaversion.viaversion.libs.gson.JsonParser;
import com.viaversion.viaversion.libs.gson.JsonObject;
import net.raphimc.viabedrock.api.resourcepack.ui.ServerFormUi;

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
    void retainedActionProgramsRebuildTheSameButtonAndRejectNonActionForms() {
        final String ui = """
                {"namespace":"server_form","third_party_server_screen":{"$screen_content":"server_form.main_screen_content"},
                 "main_screen_content":{"type":"grid","collection_name":"form_buttons","grid_item_template":"server_form.row"},
                 "row":{"type":"button","size":[100,20],"$pressed_button_name":"button.form_button_click","controls":[
                   {"caption":{"type":"label","text":"#form_button_text"}},
                   {"decoration":{"type":"label","visible":false,"text":"DECORATION"}}]}}
                """.replace("DECORATION", "x".repeat(8192));
        final var form = JsonParser.parseString("""
                {"type":"form","title":"Results","content":"","elements":[]}
                """).getAsJsonObject();
        for (int index = 0; index < 160; index++) {
            final var button = new JsonObject();
            button.addProperty("type", "button");
            button.addProperty("text", "Choice " + index);
            form.getAsJsonArray("elements").add(button);
        }
        final var resolver = new ServerFormUi(List.of(Map.of(
            "ui/server_form.json", ui.getBytes(StandardCharsets.UTF_8))));
        final var scene = resolver.resolve(form);
        assertNotNull(scene);
        final var message = new NativeFormMessage(7, ServerFormUi.transport(scene));
        final String expanded = BedrockNativeForms.expandProgram(message.scene());
        final var rebuilt = BedrockFormScene.parse(expanded);
        assertEquals(159, rebuilt.root().children().get(159).action());
        assertEquals("Choice 159", rebuilt.fallback().buttons().getLast().caption());
        assertThrows(IllegalArgumentException.class, () -> new NativeFormMessage(7, expanded));
        final var invalid = JsonParser.parseString(message.scene()).getAsJsonObject();
        invalid.getAsJsonObject("program").getAsJsonObject("form").addProperty("type", "custom_form");
        assertThrows(IllegalArgumentException.class, () -> BedrockNativeForms.expandProgram(invalid.toString()));
    }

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
            BedrockNativeForms.acceptProgram(oldSession, new NativeFormMessage(7, "{}"));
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

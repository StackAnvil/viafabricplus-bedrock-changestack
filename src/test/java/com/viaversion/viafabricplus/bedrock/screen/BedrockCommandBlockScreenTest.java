/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.raphimc.viabedrock.api.model.CommandBlockOpen;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class BedrockCommandBlockScreenTest {
    @Test
    void serverCloseReturnsToTheWorldWithoutAFrameThatOmitsTheLevel() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var game = mock(Minecraft.class);
        final var gui = mock(Gui.class);
        final var field = Minecraft.class.getField("gui");
        field.setAccessible(true);
        field.set(game, gui);
        game.level = mock(ClientLevel.class);
        when(game.getConnection()).thenReturn(mock(ClientPacketListener.class));
        final var accept = BedrockCommandBlockScreen.class.getDeclaredMethod("accept", Minecraft.class, CommandBlockOpen.class);
        accept.setAccessible(true);
        try (final var singleton = mockStatic(Minecraft.class); final var permissions = mockStatic(BedrockInputPermissions.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            permissions.when(BedrockInputPermissions::isBedrockConnection).thenReturn(true);
            final var constructor = BedrockCommandBlockScreen.class.getDeclaredConstructor(CommandBlockEntity.class, Connection.class, byte.class);
            constructor.setAccessible(true);
            final var screen = constructor.newInstance(mock(CommandBlockEntity.class), mock(Connection.class), (byte) 3);
            when(gui.screen()).thenReturn(screen);
            accept.invoke(null, game, new CommandBlockOpen(false, (byte) 2, null));
            verify(gui, never()).setScreen(any());
            accept.invoke(null, game, new CommandBlockOpen(false, (byte) 3, null));
        }
        verify(gui).setScreen(null);
        // Minecraft.setScreenAndShow draws one frame without the level, which flashed behind the closing screen.
        verify(game, never()).setScreenAndShow(any());
    }
}

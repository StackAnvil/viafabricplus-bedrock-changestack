/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;

import static org.mockito.Mockito.mockStatic;

public final class MinecraftFixture {

    private MinecraftFixture() {
    }

    public static void attachGui(final Minecraft client, final Gui gui) throws ReflectiveOperationException {
        final Field field = Minecraft.class.getDeclaredField("gui");
        field.setAccessible(true);
        field.set(client, gui);
    }

    public static MockedStatic<Minecraft> use(final Minecraft client) {
        final var singleton = mockStatic(Minecraft.class);
        try {
            singleton.when(Minecraft::getInstance).thenReturn(client);
            return singleton;
        } catch (RuntimeException | Error failure) {
            singleton.close();
            throw failure;
        }
    }
}

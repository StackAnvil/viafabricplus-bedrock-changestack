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

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonObject;
import java.util.UUID;
import net.raphimc.viabedrock.api.model.NativeHudMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class NativeHudOverlayStateTest {
    @Test
    void keepsIndependentClocksThroughReplacementExpirationAndClear() {
        final var title = new NativeHudOverlayState();
        final var actionbar = new NativeHudOverlayState();
        final String scene = scene();
        assertFalse(title.accept(new NativeHudMessage(scene, false, 100)));
        title.accept(new NativeHudMessage(scene, true, 100));
        actionbar.accept(new NativeHudMessage(scene, true, 60));
        for (int i = 0; i < 40; i++) { title.tick(); actionbar.tick(); }
        assertEquals(2_025_000_000L, title.time(.5F));
        title.accept(new NativeHudMessage(scene(), false, 100));
        assertEquals(2_000_000_000L, title.time(0));
        actionbar.accept(new NativeHudMessage(scene(), true, 60));
        assertEquals(0, actionbar.time(0));
        for (int i = 0; i < 60; i++) { title.tick(); actionbar.tick(); }
        assertFalse(title.active());
        assertFalse(actionbar.active());
        assertFalse(title.accept(new NativeHudMessage(scene, false, 100)));
        actionbar.accept(new NativeHudMessage(scene, true, 60));
        title.accept(new NativeHudMessage("", false, 0));
        assertTrue(actionbar.active());
        actionbar.accept(new NativeHudMessage("", false, 0));
        assertFalse(actionbar.active());
        assertNull(actionbar.scene());
        title.accept(new NativeHudMessage(scene, true, 0));
        assertFalse(title.active());
    }

    private static String scene() {
        final var root = new JsonObject();
        root.addProperty("type", "label");
        root.addProperty("text", UUID.randomUUID().toString());
        final var scene = new JsonObject();
        scene.addProperty("format", 1);
        scene.add("root", root);
        return scene.toString();
    }
}

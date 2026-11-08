/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viaversion.libs.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NativeInventoryHelpTextTest {
    @Test
    void inputNamesReplaceVisibleComponentTextWithoutChangingFormattingOrHiddenContent() {
        final var scene = JsonParser.parseString("""
                {"root":{"type":"panel","children":[
                  {"type":"label","text":"Press :_input_key.inventory:",
                   "text_component":{"text":"Press ","extra":[{"text":":_input_key.inventory:","color":"#ded605"}]}},
                  {"type":"label","visible":false,"text":":unsupported:","text_component":":unsupported:"}
                ]}}
                """).getAsJsonObject();
        NativeInventoryHelpText.resolve(scene, token -> token.equals("_input_key.inventory") ? "$E" : null);
        final var label = scene.getAsJsonObject("root").getAsJsonArray("children").get(0).getAsJsonObject();
        assertEquals("Press $E", label.get("text").getAsString());
        final var styled = label.getAsJsonObject("text_component").getAsJsonArray("extra").get(0).getAsJsonObject();
        assertEquals("$E", styled.get("text").getAsString());
        assertEquals("#ded605", styled.get("color").getAsString());
        final var hidden = scene.getAsJsonObject("root").getAsJsonArray("children").get(1).getAsJsonObject();
        assertEquals(":unsupported:", hidden.get("text").getAsString());
        hidden.addProperty("visible", true);
        assertThrows(IllegalArgumentException.class, () -> NativeInventoryHelpText.resolve(scene, token -> null));
    }
}

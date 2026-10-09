/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonParser;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockAttachableBindingsTest {
    @Test
    void bindsHeldItemsByHandednessAndMovesTheUsingSpyglassToTheHead() throws Exception {
        final var binding = new BedrockAttachableBindings(JsonParser.parseString("""
            {"bones":[{"name":"scope","binding":"q.item_slot_to_bone_name(q.main_hand_item_use_duration > 0 ? 'head' : c.item_slot)"}]}
            """).getAsJsonObject());
        final var transforms = Map.of("rightItem", 5F, "leftItem", -5F, "head", 0F);
        for (final boolean right : new boolean[]{true,false}) {
            final var queries = new java.util.HashMap<>(BedrockAttachableBindings.queries(right));
            queries.put("main_hand_item_use_duration", 0F);
            for (final String slot : new String[]{"main_hand", "off_hand"}) {
                final var resolved = binding.evaluate(new BedrockActorAnimation.Frame(queries, Map.of(), Map.of("item_slot", slot)));
                assertEquals((slot.equals("main_hand") == right) ? 5F : -5F, transforms.get(resolved.get("scope")));
            }
            queries.put("main_hand_item_use_duration", 1F);
            assertEquals(0F, transforms.get(binding.evaluate(new BedrockActorAnimation.Frame(queries, Map.of(), Map.of("item_slot", "main_hand"))).get("scope")));
        }
    }
}

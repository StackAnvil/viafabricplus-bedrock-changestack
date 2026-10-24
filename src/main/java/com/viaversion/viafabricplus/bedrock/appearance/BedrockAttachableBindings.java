/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Authored binding expressions use the equipped slot and the owner's native skeleton. */
public final class BedrockAttachableBindings {
    private final Map<String, BedrockMolang.Program> programs;

    public BedrockAttachableBindings(final JsonObject geometry) throws IOException {
        final Map<String, BedrockMolang.Program> programs = new LinkedHashMap<>();
        if (geometry.has("bones")) for (final var value : geometry.getAsJsonArray("bones")) {
            final var bone = value.getAsJsonObject();
            if (bone.has("binding")) programs.put(bone.get("name").getAsString(),
                    BedrockMolang.Program.parse(new JsonPrimitive(bone.get("binding").getAsString()), 0));
        }
        this.programs = Collections.unmodifiableMap(programs);
    }

    /** Declared anchors can be inspected before the equipped item's scripts run. */
    public Set<String> bones() {
        return this.programs.keySet();
    }

    Map<String, String> evaluate(final BedrockMolang molang) throws IOException {
        final Map<String, String> result = new LinkedHashMap<>();
        for (final var entry : this.programs.entrySet()) {
            final var value = molang.value(entry.getValue());
            if (!value.isString()) throw new IOException("Attachable binding did not return an owner bone name");
            final String bone = value.getAsString();
            if (bone.isBlank()) throw new IOException("Attachable binding did not resolve an owner bone");
            result.put(entry.getKey(), bone);
        }
        return Map.copyOf(result);
    }

    public static Map<String, Object> queries() {
        return Map.of("item_slot_to_bone_name", (BedrockActorAnimation.Query) arguments -> {
            if (arguments.isEmpty() || !(arguments.getFirst() instanceof String slot)) return "";
            return switch (slot) {
                case "main_hand" -> "rightitem";
                case "off_hand" -> "leftitem";
                default -> slot;
            };
        });
    }
}

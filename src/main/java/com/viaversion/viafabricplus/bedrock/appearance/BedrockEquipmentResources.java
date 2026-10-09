/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;

/** Native equipment inherits the bundled target library below accepted server overrides. */
public final class BedrockEquipmentResources {
    private static ResourcePackStorage source, equipment;

    private BedrockEquipmentResources() {}

    public static ResourcePackStorage get(final ResourcePackStorage accepted) throws IOException {
        if (accepted == null) return null;
        if (source != accepted) {
            equipment = merge(BedrockBuiltinAssets.load().library(),
                    NativeActorLibrary.resources(accepted.getPackStackBottomToTop(), accepted::isServerPack));
            source = accepted;
        }
        return equipment;
    }

    static ResourcePackStorage merge(final BedrockResourceLibrary builtin,
                                     final List<NativeActorLibrary.Layer> accepted) throws IOException {
        final List<NativeActorLibrary.Layer> layers = new ArrayList<>(
                NativeActorLibrary.resources(builtin.resourcePacks(), _ -> false));
        layers.addAll(accepted);
        final BedrockResourceLibrary library = BedrockResourceLibrary.withServerPacks(builtin,
                accepted.stream().map(NativeActorLibrary.Layer::resources).toList());
        final Set<String> equippedModels = new HashSet<>();
        for (final var layer : layers) {
            for (final var entry : layer.resources().entrySet()) {
                if (!entry.getKey().startsWith("attachables/") || !entry.getKey().endsWith(".json")) continue;
                final JsonObject attachable = JsonParser.parseString(new String(entry.getValue(),
                        StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("minecraft:attachable");
                if (attachable == null) continue;
                final JsonObject geometries = attachable.getAsJsonObject("description").getAsJsonObject("geometry");
                if (geometries != null) geometries.entrySet().forEach(entryModel -> equippedModels.add(entryModel.getValue().getAsString()));
            }
        }
        final List<NativeActorLibrary.Layer> resolved = new ArrayList<>();
        for (final var layer : layers) {
            final var resources = new LinkedHashMap<>(layer.resources());
            for (final var entry : layer.resources().entrySet()) {
                if (!entry.getKey().startsWith("models/") || !entry.getKey().endsWith(".json")) continue;
                final JsonObject document = JsonParser.parseString(
                        new String(entry.getValue(), StandardCharsets.UTF_8)).getAsJsonObject();
                if (document.has("minecraft:geometry") || document.keySet().stream()
                        .noneMatch(name -> name.startsWith("geometry.") && name.contains(":"))) continue;
                // Equipment needs only declared models; their parents resolve against the complete library.
                final JsonArray geometries = new JsonArray();
                for (final var definition : document.entrySet()) {
                    if (!definition.getKey().startsWith("geometry.")
                            || !equippedModels.contains(definition.getKey().split(":", -1)[0])) continue;
                    final JsonObject selected = new JsonObject();
                    if (document.has("format_version")) selected.add("format_version", document.get("format_version"));
                    selected.add(definition.getKey(), definition.getValue());
                    geometries.add(BedrockLegacyGeometry.read(selected,
                            definition.getKey().split(":", -1)[0], library::model));
                }
                if (geometries.isEmpty()) continue;
                final JsonObject normalized = new JsonObject();
                normalized.addProperty("format_version", "1.12.0");
                normalized.add("minecraft:geometry", geometries);
                resources.put(entry.getKey(), normalized.toString().getBytes(StandardCharsets.UTF_8));
            }
            resolved.add(new NativeActorLibrary.Layer(layer.server(), resources));
        }
        return ResourcePackStorage.nativeActors(resolved);
    }

    public static void clear() {
        source = null;
        equipment = null;
    }
}

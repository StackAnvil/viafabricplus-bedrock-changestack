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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.pistonmaster.cubeconverter.parser.bedrock.controller.BedrockControllerParser;

/** Render-controller part visibility evaluated in the animated actor's variable scope. */
final class BedrockActorVisibility {
    private final List<Controller> controllers;
    private final Map<String, String> geometries;

    private BedrockActorVisibility(final List<Controller> controllers, final Map<String, String> geometries) {
        this.controllers = List.copyOf(controllers);
        this.geometries = Map.copyOf(geometries);
    }

    static BedrockActorVisibility read(final JsonObject entity,
                                       final Map<String, JsonObject> definitions) throws IOException {
        final List<Controller> controllers = new ArrayList<>();
        final JsonElement references = entity.get("render_controllers");
        if (references != null) {
            for (final var reference : references.getAsJsonArray()) {
                final String name;
                final JsonElement condition;
                if (reference.isJsonPrimitive() && reference.getAsJsonPrimitive().isString()) {
                    name = reference.getAsString();
                    condition = null;
                } else {
                    if (reference.getAsJsonObject().size() != 1)
                        throw new IOException("Invalid actor render controller reference");
                    final var entry = reference.getAsJsonObject().entrySet().iterator().next();
                    name = entry.getKey();
                    condition = entry.getValue();
                }
                final JsonObject definition = definitions.get(name);
                if (definition == null) continue;
                final List<Rule> rules = new ArrayList<>();
                final var visibility = definition.getAsJsonArray("part_visibility");
                if (visibility != null) {
                    final JsonArray normalized = new JsonArray();
                    int count = 0;
                    for (final var group : visibility) {
                        final JsonObject values = new JsonObject();
                        for (final var entry : group.getAsJsonObject().entrySet()) {
                            if (entry.getKey().length() > 512 || ++count > 4096)
                                throw new IOException("Too many actor part visibility rules");
                            final JsonElement value = entry.getValue();
                            if (!value.isJsonNull() && !value.isJsonPrimitive())
                                throw new IOException("Invalid actor part visibility expression");
                            values.add(entry.getKey(), value.isJsonNull()
                                    ? new JsonPrimitive(1)
                                    : value.getAsJsonPrimitive().isBoolean()
                                            ? new JsonPrimitive(value.getAsBoolean() ? 1 : 0)
                                            : value);
                        }
                        normalized.add(values);
                    }
                    final var declarations = BedrockControllerParser.partVisibility(
                            GsonTrees.toViaVersion(normalized));
                    for (final var declaration : declarations) {
                        rules.add(new Rule(BedrockBonePattern.wildcard(declaration.pattern()),
                                expression(new JsonPrimitive(declaration.expression()))));
                    }
                }
                // A controller can pick its geometry from an array, as in "array.geometries[q.property('x')]".
                final Map<String, List<BedrockMolang.Program>> geometryArrays = new LinkedHashMap<>();
                final JsonObject arrays = definition.has("arrays") && definition.get("arrays").isJsonObject()
                        ? definition.getAsJsonObject("arrays") : null;
                if (arrays != null && arrays.has("geometries") && arrays.get("geometries").isJsonObject()) {
                    for (final var array : arrays.getAsJsonObject("geometries").entrySet()) {
                        if (!array.getValue().isJsonArray() || array.getValue().getAsJsonArray().size() > 4096)
                            throw new IOException("Invalid actor geometry array");
                        final List<BedrockMolang.Program> values = new ArrayList<>();
                        for (final var value : array.getValue().getAsJsonArray()) values.add(expression(value));
                        final String arrayName = array.getKey();
                        geometryArrays.put(arrayName.regionMatches(true, 0, "array.", 0, 6) ? arrayName.substring(6) : arrayName,
                                List.copyOf(values));
                    }
                }
                controllers.add(new Controller(name, expression(condition),
                        definition.has("geometry") ? expression(definition.get("geometry")) : null,
                        Map.copyOf(geometryArrays), List.copyOf(rules)));
                if (controllers.size() > 256) throw new IOException("Too many actor render controllers");
            }
        }
        final Map<String, String> geometries = new LinkedHashMap<>();
        if (entity.has("geometry"))
            entity.getAsJsonObject("geometry").entrySet()
                    .forEach(entry -> geometries.put(entry.getKey(), entry.getValue().getAsString()));
        return new BedrockActorVisibility(controllers, geometries);
    }

    private static BedrockMolang.Program expression(final JsonElement value) throws IOException {
        return BedrockMolang.Program.parse(value != null && value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isBoolean()
                ? new JsonPrimitive(value.getAsBoolean() ? 1 : 0) : value, 1);
    }

    BedrockActorAnimation.Visibility sample(final BedrockMolang molang) {
        return this.sample(molang, null);
    }

    BedrockActorAnimation.Visibility sample(final BedrockMolang molang, final List<BedrockActorAnimation.Layer> layers) {
        if (this.controllers.isEmpty()) return BedrockActorAnimation.Visibility.UNSPECIFIED;
        molang.binding("geometry", this.geometries);
        final String primary = this.geometries.get("default");
        final List<List<BedrockActorAnimation.PartVisibility>> selected = new ArrayList<>();
        for (final Controller controller : this.controllers) {
            if (molang.evaluate(controller.condition, 0) == 0) continue;
            if (!controller.geometryArrays.isEmpty()) {
                final Map<String, String[]> arrays = new HashMap<>();
                controller.geometryArrays.forEach((name, values) -> arrays.put(name,
                        values.stream().map(value -> molang.value(value).getAsString()).toArray(String[]::new)));
                molang.binding("array", arrays);
            }
            final String geometry = controller.geometry == null || (layers == null && primary == null)
                    ? null : molang.value(controller.geometry).getAsString();
            // The body visibility filter must not discard a secondary controller's overlay.
            if (layers != null) layers.add(new BedrockActorAnimation.Layer(controller.name, geometry));
            if (primary != null && geometry != null && !primary.equals(geometry)) continue;
            final List<BedrockActorAnimation.PartVisibility> parts = new ArrayList<>();
            for (final Rule rule : controller.rules)
                parts.add(new BedrockActorAnimation.PartVisibility(rule.pattern, molang.evaluate(rule.expression, 0) != 0));
            selected.add(List.copyOf(parts));
        }
        return new BedrockActorAnimation.Visibility(true, List.copyOf(selected));
    }

    private record Controller(String name, BedrockMolang.Program condition, BedrockMolang.Program geometry,
                              Map<String, List<BedrockMolang.Program>> geometryArrays, List<Rule> rules) {}
    private record Rule(BedrockBonePattern pattern, BedrockMolang.Program expression) {}
}

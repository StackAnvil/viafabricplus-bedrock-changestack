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

import com.google.common.base.Ascii;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Resolves legacy geometry inheritance before its model reaches the renderer or wire format. */
final class BedrockLegacyGeometry {
    private BedrockLegacyGeometry() {}

    static JsonObject read(
            final JsonObject document,
            final String identifier,
            final BedrockClassicModel.ModelSource source)
            throws IOException {
        final Map<String, Definition> definitions = legacyDefinitions(document);
        if (!definitions.containsKey(identifier) && source.find(identifier) == null) return null;
        final JsonObject selected = resolveLegacy(definitions, identifier, new HashSet<>(), source);
        final JsonObject description = new JsonObject();
        description.addProperty("identifier", identifier);
        description.add("texture_width", selected.remove("texturewidth"));
        description.add("texture_height", selected.remove("textureheight"));
        for (final String field :
                new String[] {
                    "visible_bounds_width", "visible_bounds_height", "visible_bounds_offset"
                }) {
            if (selected.has(field)) description.add(field, selected.remove(field));
        }
        selected.add("description", description);
        normalizeLegacyBones(selected.getAsJsonArray("bones"));
        return selected;
    }

    private static Map<String, Definition> legacyDefinitions(final JsonObject document)
            throws IOException {
        final Map<String, Definition> definitions = new LinkedHashMap<>();
        for (final var entry : document.entrySet()) {
            if (!entry.getKey().startsWith("geometry.")) continue;
            final String[] names = entry.getKey().split(":", -1);
            if (names.length > 2
                    || names.length == 2
                            && !BedrockClassicModel.IDENTIFIER.matcher(names[1]).matches())
                throw new IOException("The classic skin geometry has an invalid parent name");
            if (!BedrockClassicModel.IDENTIFIER.matcher(names[0]).matches()
                    || definitions.putIfAbsent(
                                    names[0],
                                    new Definition(
                                            entry.getValue().getAsJsonObject(),
                                            names.length == 2 ? names[1] : ""))
                            != null) throw new IOException("The skin geometry name is ambiguous");
        }
        if (definitions.values().stream().anyMatch(model -> !model.parent().isEmpty())
                && document.has("format_version")) {
            final String[] version = document.get("format_version").getAsString().split("\\.");
            if (Integer.parseInt(version[0]) > 1
                    || Integer.parseInt(version[0]) == 1
                            && version.length > 1
                            && Integer.parseInt(version[1]) >= 12)
                throw new IOException("Geometry inheritance requires a format version before 1.12");
        }
        return definitions;
    }

    private static JsonObject resolveLegacy(
            final Map<String, Definition> definitions,
            final String name,
            final Set<String> ancestors,
            final BedrockClassicModel.ModelSource source)
            throws IOException {
        Definition definition = definitions.get(name);
        if (definition == null) {
            final JsonObject document = source.find(name);
            if (document != null) {
                if (document.has("minecraft:geometry")) {
                    for (final var element : document.getAsJsonArray("minecraft:geometry")) {
                        final JsonObject model = element.getAsJsonObject();
                        final JsonObject description = model.getAsJsonObject("description");
                        if (!name.equals(description.get("identifier").getAsString())) continue;
                        if (definition != null)
                            throw new IOException("The skin geometry name is ambiguous");
                        final JsonObject legacy = model.deepCopy();
                        legacy.remove("description");
                        for (final String dimension : new String[] {"width", "height"}) {
                            if (description.has("texture_" + dimension))
                                legacy.add(
                                        "texture" + dimension,
                                        description.get("texture_" + dimension).deepCopy());
                        }
                        for (final var field : description.entrySet()) {
                            if (field.getKey().startsWith("visible_bounds_"))
                                legacy.add(field.getKey(), field.getValue().deepCopy());
                        }
                        definition = new Definition(legacy, "");
                    }
                } else {
                    final var library = legacyDefinitions(document);
                    library.forEach(definitions::putIfAbsent);
                    definition = definitions.get(name);
                }
                if (definition != null) definitions.put(name, definition);
            }
        }
        if (definition == null) throw new IOException("The pack is missing a skin geometry parent");
        if (ancestors.size() >= 32 || !ancestors.add(name))
            throw new IOException("The skin geometry has an invalid inheritance chain");
        final JsonObject parent =
                definition.parent().isEmpty()
                        ? null
                        : resolveLegacy(definitions, definition.parent(), ancestors, source);
        final JsonObject selected = definition.model().deepCopy();
        for (final String dimension : new String[] {"texturewidth", "textureheight"}) {
            if (!selected.has(dimension))
                selected.addProperty(
                        dimension, parent == null ? 64 : parent.get(dimension).getAsInt());
        }
        final Map<String, JsonObject> bones = new LinkedHashMap<>();
        if (parent != null) {
            for (final var element : parent.getAsJsonArray("bones")) {
                final JsonObject bone = element.getAsJsonObject();
                bones.put(bone.get("name").getAsString(), bone.deepCopy());
            }
        }
        final Set<String> localNames = new HashSet<>();
        if (selected.has("bones")) {
            for (final var element : selected.getAsJsonArray("bones")) {
                final JsonObject bone = element.getAsJsonObject();
                final String boneName = Ascii.toLowerCase(bone.get("name").getAsString());
                bone.addProperty("name", boneName);
                if (bone.has("parent") && !bone.get("parent").isJsonNull())
                    bone.addProperty("parent", Ascii.toLowerCase(bone.get("parent").getAsString()));
                if (boneName.isBlank() || !localNames.add(boneName))
                    throw new IOException("The skin geometry has a duplicate or empty bone name");
                applyCubeDefaults(bone);
                if (bone.has("poly_mesh"))
                    normalizeMesh(
                            bone.getAsJsonObject("poly_mesh"),
                            selected.get("texturewidth").getAsInt(),
                            selected.get("textureheight").getAsInt());
                final JsonObject inherited = bones.put(boneName, bone);
                if (inherited != null && inherited.has("cubes")
                        && !(bone.has("reset") && bone.get("reset").getAsBoolean())) {
                    final JsonArray cubes = inherited.getAsJsonArray("cubes").deepCopy();
                    if (bone.has("inflate") && bone.get("inflate").getAsFloat() != 0) {
                        for (final var cube : cubes)
                            cube.getAsJsonObject().add("inflate", bone.get("inflate").deepCopy());
                    }
                    if (bone.has("cubes")) cubes.addAll(bone.getAsJsonArray("cubes"));
                    if (cubes.size() > 2048)
                        throw new IOException("The skin geometry has too many cubes");
                    bone.add("cubes", cubes);
                }
                if (inherited != null && inherited.has("poly_mesh")) {
                    if (bone.has("poly_mesh"))
                        bone.add(
                                "poly_mesh",
                                mergeMeshes(
                                        inherited.getAsJsonObject("poly_mesh"),
                                        bone.getAsJsonObject("poly_mesh")));
                    else bone.add("poly_mesh", inherited.get("poly_mesh").deepCopy());
                }
            }
        }
        if (bones.size() > 256) throw new IOException("The skin geometry has too many bones");
        final JsonArray merged = new JsonArray();
        bones.values().forEach(merged::add);
        selected.add("bones", merged);
        ancestors.remove(name);
        return selected;
    }

    private static void normalizeLegacyBones(final JsonArray bones) {
        for (final var element : bones) {
            final JsonObject bone = element.getAsJsonObject();
            if (bone.get("neverRender") instanceof JsonPrimitive flag && flag.getAsBoolean()) {
                bone.add("cubes", new JsonArray());
                bone.remove("poly_mesh");
            }
        }
    }

    private static void applyCubeDefaults(final JsonObject bone) {
        if (!bone.has("cubes")) return;
        for (final var cubeElement : bone.getAsJsonArray("cubes")) {
            final JsonObject cube = cubeElement.getAsJsonObject();
            for (final String field : new String[] {"mirror", "inflate"}) {
                if (!cube.has(field) && bone.has(field))
                    cube.add(field, bone.get(field).deepCopy());
            }
        }
    }

    private static void normalizeMesh(final JsonObject mesh, final int width, final int height)
            throws IOException {
        for (final String field : new String[] {"positions", "normals", "uvs"}) {
            if (!mesh.has(field)
                    || !mesh.get(field).isJsonArray()
                    || mesh.getAsJsonArray(field).size() > 65536)
                throw new IOException("The skin polygon mesh has invalid vertices");
        }
        if (!mesh.has("normalized_uvs") || !mesh.get("normalized_uvs").getAsBoolean()) {
            for (final var element : mesh.getAsJsonArray("uvs")) {
                final JsonArray uv = element.getAsJsonArray();
                if (uv.size() != 2) throw new IOException("The skin polygon mesh has invalid UVs");
                uv.set(0, new JsonPrimitive(uv.get(0).getAsDouble() / width));
                uv.set(1, new JsonPrimitive(uv.get(1).getAsDouble() / height));
            }
            mesh.addProperty("normalized_uvs", true);
        }
        if (mesh.get("polys").isJsonPrimitive()) {
            final int vertices =
                    switch (mesh.get("polys").getAsString()) {
                        case "tri_list" -> 3;
                        case "quad_list" -> 4;
                        default ->
                                throw new IOException(
                                        "The skin polygon mesh has an invalid polygon format");
                    };
            final int count = mesh.getAsJsonArray("positions").size();
            if (count % vertices != 0)
                throw new IOException("The skin polygon mesh has an incomplete polygon");
            final JsonArray polygons = new JsonArray();
            for (int index = 0; index < count; index += vertices) {
                final JsonArray polygon = new JsonArray();
                for (int vertex = index; vertex < index + vertices; vertex++) {
                    final JsonArray indices = new JsonArray();
                    indices.add(vertex);
                    indices.add(vertex);
                    indices.add(vertex);
                    polygon.add(indices);
                }
                polygons.add(polygon);
            }
            mesh.add("polys", polygons);
        }
        for (final var polygon : mesh.getAsJsonArray("polys")) {
            final JsonArray vertices = polygon.getAsJsonArray();
            if (vertices.size() != 3 && vertices.size() != 4)
                throw new IOException("The skin polygon mesh has an invalid polygon");
            for (final var vertex : vertices) {
                final JsonArray indices = vertex.getAsJsonArray();
                if (indices.size() != 3)
                    throw new IOException("The skin polygon mesh has invalid indices");
                final String[] fields = {"positions", "normals", "uvs"};
                for (int component = 0; component < 3; component++) {
                    final int index = indices.get(component).getAsInt();
                    if (index < 0 || index >= mesh.getAsJsonArray(fields[component]).size())
                        throw new IOException("The skin polygon mesh has an invalid vertex index");
                }
            }
        }
    }

    private static JsonObject mergeMeshes(final JsonObject inherited, final JsonObject child)
            throws IOException {
        final JsonObject target = inherited.deepCopy();
        final int positions = target.getAsJsonArray("positions").size();
        final int normals = target.getAsJsonArray("normals").size();
        final int uvs = target.getAsJsonArray("uvs").size();
        for (final String field : new String[] {"positions", "normals", "uvs"}) {
            target.getAsJsonArray(field).addAll(child.getAsJsonArray(field).deepCopy());
            if (target.getAsJsonArray(field).size() > 65536)
                throw new IOException("The assembled skin polygon mesh has too many vertices");
        }
        for (final var element : child.getAsJsonArray("polys")) {
            final JsonArray polygon = new JsonArray();
            for (final var vertex : element.getAsJsonArray()) {
                final JsonArray indices = vertex.getAsJsonArray();
                if (indices.size() != 3)
                    throw new IOException("The inherited polygon mesh has invalid indices");
                final JsonArray shifted = new JsonArray();
                shifted.add(indices.get(0).getAsInt() + positions);
                shifted.add(indices.get(1).getAsInt() + normals);
                shifted.add(indices.get(2).getAsInt() + uvs);
                polygon.add(shifted);
            }
            target.getAsJsonArray("polys").add(polygon);
        }
        return target;
    }

    private record Definition(JsonObject model, String parent) {}
}

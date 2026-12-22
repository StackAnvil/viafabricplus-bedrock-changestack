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

import static com.google.gson.JsonParser.parseString;

import com.google.common.base.Ascii;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.viaversion.viaversion.libs.gson.JsonParser;

import net.pistonmaster.cubeconverter.parser.bedrock.geometry.LegacyGeometry;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Set;

/** Resolves legacy geometry inheritance before its model reaches the renderer or wire format. */
final class BedrockLegacyGeometry {
    private BedrockLegacyGeometry() {}

    static JsonObject read(
            final JsonObject document,
            final String identifier,
            final BedrockClassicModel.ModelSource source)
            throws IOException {
        final var names = validate(document);
        final var external = names.contains(identifier) ? null : source.find(identifier);
        if (!names.contains(identifier) && external == null) return null;
        final JsonObject selected;
        try {
            // Resource packs use Minecraft Gson, while CubeConverter uses ViaVersion Gson.
            final var resolved = LegacyGeometry.resolve(JsonParser.parseString(document.toString()).getAsJsonObject(),
                    identifier, name -> {
                        try {
                            final var library = identifier.equals(name) ? external : source.find(name);
                            if (library == null) return null;
                            validate(library);
                            return JsonParser.parseString(library.toString()).getAsJsonObject();
                        } catch (IOException failure) {
                            throw new UncheckedIOException(failure);
                        }
                    }, new LegacyGeometry.Limits(32, 256, 2048, 65536, 65536));
            selected = parseString(resolved.toString()).getAsJsonObject();
        } catch (UncheckedIOException failure) {
            throw failure.getCause();
        } catch (IllegalArgumentException failure) {
            throw new IOException("Invalid legacy geometry", failure);
        }
        for (final String dimension : new String[] {"texturewidth", "textureheight"}) {
            if (!selected.has(dimension)) selected.addProperty(dimension, 64);
        }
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

    private static void checkDepth(final JsonElement value, final int remaining) throws IOException {
        if (remaining < 0) throw new IOException("The skin geometry is nested too deeply");
        if (value instanceof JsonArray array) {
            for (final var child : array) checkDepth(child, remaining - 1);
        } else if (value instanceof JsonObject object) {
            for (final var entry : object.entrySet()) checkDepth(entry.getValue(), remaining - 1);
        }
    }

    private static Set<String> validate(final JsonObject document) throws IOException {
        // Both Gson conversions traverse every sibling. Allow the document and modern geometry array
        // above the model, without applying the selected model's numeric bounds to unrelated data.
        checkDepth(document, BedrockClassicModel.MAX_MODEL_DEPTH + 2);
        final Set<String> definitions = new HashSet<>();
        boolean inherited = false;
        for (final var entry : document.entrySet()) {
            if (!entry.getKey().startsWith("geometry.")) continue;
            final String[] names = entry.getKey().split(":", -1);
            if (names.length > 2
                    || names.length == 2
                            && !BedrockClassicModel.IDENTIFIER.matcher(names[1]).matches())
                throw new IOException("The classic skin geometry has an invalid parent name");
            if (!BedrockClassicModel.IDENTIFIER.matcher(names[0]).matches()
                    || !definitions.add(names[0])) throw new IOException("The skin geometry name is ambiguous");
            inherited |= names.length == 2;
        }
        if (inherited && document.has("format_version")) {
            final String[] version = document.get("format_version").getAsString().split("\\.");
            if (Integer.parseInt(version[0]) > 1
                    || Integer.parseInt(version[0]) == 1
                            && version.length > 1
                            && Integer.parseInt(version[1]) >= 12)
                throw new IOException("Geometry inheritance requires a format version before 1.12");
        }
        return definitions;
    }

    private static void normalizeLegacyBones(final JsonArray bones) {
        for (final var element : bones) {
            final JsonObject bone = element.getAsJsonObject();
            bone.addProperty("name", Ascii.toLowerCase(bone.get("name").getAsString()));
            if (bone.has("parent") && !bone.get("parent").isJsonNull())
                bone.addProperty("parent", Ascii.toLowerCase(bone.get("parent").getAsString()));
            applyCubeDefaults(bone);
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

}

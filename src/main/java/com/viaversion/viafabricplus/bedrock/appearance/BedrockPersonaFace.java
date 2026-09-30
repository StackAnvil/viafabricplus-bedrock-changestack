/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.raphimc.viabedrock.protocol.model.SkinData.AnimationData;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Composes equipped face layers and binds the extracted head and hat meshes to their strip. */
final class BedrockPersonaFace {
    private BedrockPersonaFace() {}

    static BedrockPersonaModel.Converted assemble(
            final BedrockPersonaModel.Converted preview,
            final BedrockCharacterProfiles.Slot slot,
            final Map<String, BedrockPersonaAssets.Pack> packs)
            throws IOException {
        final List<Layer> layers = new ArrayList<>();
        final Map<String, JsonObject> meshes = new LinkedHashMap<>();
        int size = 32, frames = 1;
        for (final var pack : packs.values()) {
            final var recipes = BedrockPersonaSources.recipes(pack, slot);
            for (final var texture :
                    BedrockPersonaSources.read(
                            pack,
                            source ->
                                    source.has("use_face_uv")
                                            && source.get("use_face_uv").getAsBoolean())) {
                if (recipes.size() != 1)
                    throw new IOException("A face piece has an ambiguous recipe");
                final int height = texture.image().getHeight() / texture.frames();
                if (texture.image().getWidth() != height)
                    throw new IOException("A persona face source must contain square frames");
                size = Math.max(size, height);
                frames = Math.max(frames, texture.frames());
                final String type = texture.metadata().get("piece_type").getAsString();
                layers.add(
                        new Layer(
                                texture,
                                BedrockPersonaTint.palette(texture, slot, recipes.getFirst()),
                                order(type)));
            }
            for (final var file : pack.files().entrySet()) {
                if (!file.getKey().endsWith(".meta.json")) continue;
                final JsonObject meta =
                        JsonParser.parseString(new String(file.getValue(), StandardCharsets.UTF_8))
                                .getAsJsonObject();
                if (!meta.has("piece_type")
                        || !"persona_body".equals(meta.get("piece_type").getAsString())) continue;
                final var geometries = BedrockPersonaSources.geometries(pack);
                for (final var entry : meta.getAsJsonArray("geometry_sources")) {
                    final JsonObject source = entry.getAsJsonObject();
                    if (!source.has("is_face") || !source.get("is_face").getAsBoolean()) continue;
                    final JsonObject model = geometries.get(source.get("geometry").getAsString());
                    if (model == null)
                        throw new IOException("The character is missing its face geometry");
                    for (final var bone : model.getAsJsonArray("bones")) {
                        final JsonObject mesh = bone.getAsJsonObject().deepCopy();
                        final String name = mesh.get("name").getAsString().toLowerCase(Locale.ROOT);
                        mesh.addProperty("name", name);
                        if (mesh.has("parent"))
                            mesh.addProperty(
                                    "parent",
                                    mesh.get("parent").getAsString().toLowerCase(Locale.ROOT));
                        if (meshes.putIfAbsent(name, mesh) != null)
                            throw new IOException("The character has conflicting face meshes");
                    }
                }
            }
        }
        if (layers.isEmpty()) return preview;
        if (meshes.isEmpty())
            throw new IOException("The character is missing its base face geometry");
        if (size > 1024 || (long) size * size * frames > 4 * 1024 * 1024)
            throw new IOException("The assembled face texture is too large");
        layers.sort(Comparator.comparingInt(Layer::order));
        final BufferedImage strip =
                new BufferedImage(size, size * frames, BufferedImage.TYPE_INT_ARGB);
        for (final var layer : layers) {
            final var texture = layer.texture();
            final int sourceSize = texture.image().getWidth();
            for (int frame = 0; frame < frames; frame++)
                for (int y = 0; y < size; y++) {
                    final int sy =
                            (int) (((y + 0.5F) / size) * sourceSize)
                                    + frame % texture.frames() * sourceSize;
                    for (int x = 0; x < size; x++) {
                        final int sx = (int) (((x + 0.5F) / size) * sourceSize);
                        strip.setRGB(
                                x,
                                frame * size + y,
                                BedrockPersonaTint.blend(
                                        strip.getRGB(x, frame * size + y),
                                        texture.image().getRGB(sx, sy),
                                        texture.tintMap() == null
                                                ? 0
                                                : texture.tintMap().getRGB(sx, sy),
                                        layer.palette().authored(),
                                        layer.palette().selected()));
                    }
                }
        }
        final JsonObject document = JsonParser.parseString(preview.geometry()).getAsJsonObject();
        final JsonArray models = document.getAsJsonArray("minecraft:geometry");
        final JsonArray bones = new JsonArray();
        for (final var entry : models.get(0).getAsJsonObject().getAsJsonArray("bones")) {
            final JsonObject bodyBone = entry.getAsJsonObject(), pose = bodyBone.deepCopy();
            final String name = bodyBone.get("name").getAsString();
            pose.remove("poly_mesh");
            pose.remove("cubes");
            if (meshes.containsKey(name)) {
                bones.add(meshes.remove(name));
                bodyBone.remove("poly_mesh");
                bodyBone.remove("cubes");
            } else bones.add(pose);
        }
        meshes.values().forEach(bones::add);
        final String identifier = "geometry.persona.face";
        final JsonObject model = new JsonObject(), description = new JsonObject();
        description.addProperty("identifier", identifier);
        description.addProperty("texture_width", size);
        description.addProperty("texture_height", size);
        model.add("description", description);
        model.add("bones", bones);
        models.add(model);
        final JsonObject patch = JsonParser.parseString(preview.resourcePatch()).getAsJsonObject();
        patch.getAsJsonObject("geometry").addProperty("animated_face", identifier);
        final List<AnimationData> animations = new ArrayList<>(preview.animations());
        animations.add(new AnimationData(strip, 1, frames, frames == 2 ? 1 : 0));
        return new BedrockPersonaModel.Converted(
                preview.atlas(), document.toString(), patch.toString(), List.copyOf(animations));
    }

    private static int order(final String type) throws IOException {
        if (!type.startsWith("persona_"))
            throw new IOException("A face texture has an unknown piece type");
        final String name = type.substring("persona_".length()).replace("_", "");
        for (final var value :
                net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.persona_PieceType
                        .values())
            if (value.name().replace("_", "").equalsIgnoreCase(name)) return value.getValue();
        throw new IOException("A face texture has an unknown piece type");
    }

    private record Layer(
            BedrockPersonaSources.Texture texture, BedrockPersonaTint.Palette palette, int order) {}
}

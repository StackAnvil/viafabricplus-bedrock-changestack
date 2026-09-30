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

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Replaces static preview surfaces with equipped animated geometry and texture strips. */
final class BedrockPersonaAssembler {
    private static final int FRAME_SIZE = 128;

    private BedrockPersonaAssembler() {}

    static BedrockPersonaModel.Converted assemble(
            final BedrockPersonaModel.Converted preview,
            final BedrockCharacterProfiles.Slot slot,
            final Map<String, BedrockPersonaAssets.Pack> packs)
            throws IOException {
        if (packs.isEmpty()) return preview;
        final var composed = BedrockPersonaFace.assemble(preview, slot, packs);
        final List<Surface> surfaces = new ArrayList<>();
        final Map<String, Tile> tiles = new LinkedHashMap<>();
        int x = 0, y = 0, rowHeight = 0, frames = 1;
        for (final var pack : packs.values()) {
            final var geometries = BedrockPersonaSources.geometries(pack);
            final var equipped = BedrockPersonaSources.recipes(pack, slot);
            final List<JsonObject> recipes =
                    equipped.isEmpty() ? List.of(new JsonObject()) : equipped;
            for (final var asset :
                    BedrockPersonaSources.read(
                            pack,
                            source ->
                                    source.has("geometry")
                                            && source.has("animated")
                                            && source.get("animated").getAsBoolean()
                                            && BedrockPersonaSources.matches(source, slot)
                                            && recipes.stream()
                                                    .anyMatch(
                                                            recipe ->
                                                                    BedrockPersonaGeometry.includes(
                                                                            source,
                                                                            recipe.has("id")
                                                                                    ? BedrockLimbSide
                                                                                            .fromRecipe(
                                                                                                    recipe.get(
                                                                                                                    "id")
                                                                                                            .getAsString())
                                                                                            .mask()
                                                                                    : 3)))) {
                for (final var recipe : recipes) {
                    final JsonObject source = asset.source();
                    final int sideMask =
                            recipe.has("id")
                                    ? BedrockLimbSide.fromRecipe(recipe.get("id").getAsString())
                                            .mask()
                                    : 3;
                    if (!BedrockPersonaGeometry.includes(source, sideMask)) continue;
                    final String texture = source.get("texture").getAsString();
                    final String tileId = pack.id() + "/" + texture + "/" + recipe;
                    Tile tile = tiles.get(tileId);
                    final int count = asset.frames();
                    if (tile == null) {
                        final BufferedImage image =
                                BedrockPersonaTint.apply(
                                        asset, BedrockPersonaTint.palette(asset, slot, recipe));
                        if (count < 1 || count > 256 || image.getHeight() % count != 0)
                            throw new IOException("Invalid persona animation length");
                        final int width = image.getWidth(), frameHeight = image.getHeight() / count;
                        if (width > FRAME_SIZE || frameHeight > FRAME_SIZE)
                            throw new IOException("A persona animation frame is too large");
                        if (x + width > FRAME_SIZE) {
                            x = 0;
                            y += rowHeight;
                            rowHeight = 0;
                        }
                        if (y + frameHeight > FRAME_SIZE)
                            throw new IOException(
                                    "The equipped animations exceed the texture atlas");
                        tile = new Tile(image, x, y, count, frameHeight);
                        tiles.put(tileId, tile);
                        x += width;
                        rowHeight = Math.max(rowHeight, frameHeight);
                        frames = lcm(frames, count);
                    } else if (count != tile.frames())
                        throw new IOException(
                                "A persona texture has conflicting animation lengths");
                    final JsonObject geometry =
                            geometries.get(source.get("geometry").getAsString());
                    if (geometry == null)
                        throw new IOException("A persona animation is missing its geometry");
                    surfaces.add(new Surface(geometry, tile, sideMask));
                }
            }
        }
        if (surfaces.isEmpty()) return composed;
        final JsonObject geometry = JsonParser.parseString(composed.geometry()).getAsJsonObject();
        final JsonArray models = geometry.getAsJsonArray("minecraft:geometry");
        final Map<String, JsonObject> body = new LinkedHashMap<>(),
                animated = new LinkedHashMap<>();
        models.get(0)
                .getAsJsonObject()
                .getAsJsonArray("bones")
                .forEach(
                        element -> {
                            final JsonObject bone = element.getAsJsonObject(),
                                    pose = bone.deepCopy();
                            pose.remove("poly_mesh");
                            pose.remove("cubes");
                            final String name = bone.get("name").getAsString();
                            body.put(name, bone);
                            animated.put(name, pose);
                        });
        for (final var surface : surfaces)
            for (final var element : surface.geometry().getAsJsonArray("bones")) {
                if (!BedrockPersonaGeometry.includes(
                        surface.geometry(), element.getAsJsonObject(), surface.sideMask()))
                    continue;
                final JsonObject incoming =
                        BedrockPersonaGeometry.canonical(element.getAsJsonObject());
                final String name = incoming.get("name").getAsString();
                if (!incoming.has("cubes") && !incoming.has("poly_mesh")) continue;
                if (body.containsKey(name)) {
                    body.get(name).remove("poly_mesh");
                    body.get(name).remove("cubes");
                }
                BedrockPersonaGeometry.mapUvs(
                        incoming,
                        surface.tile().image().getWidth(),
                        surface.tile().height(),
                        surface.tile().x(),
                        surface.tile().y(),
                        FRAME_SIZE);
                BedrockPersonaGeometry.merge(animated, incoming);
            }
        final String identifier = "geometry.persona.animated_pieces";
        final JsonObject model = new JsonObject(), description = new JsonObject();
        description.addProperty("identifier", identifier);
        description.addProperty("texture_width", FRAME_SIZE);
        description.addProperty("texture_height", FRAME_SIZE);
        model.add("description", description);
        final JsonArray bones = new JsonArray();
        animated.values().forEach(bones::add);
        model.add("bones", bones);
        models.add(model);
        final JsonObject patch = JsonParser.parseString(composed.resourcePatch()).getAsJsonObject();
        patch.getAsJsonObject("geometry").addProperty("animated_128x128", identifier);
        final BufferedImage strip =
                new BufferedImage(FRAME_SIZE, FRAME_SIZE * frames, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = strip.createGraphics();
        try {
            graphics.setComposite(AlphaComposite.Src);
            for (int frame = 0; frame < frames; frame++)
                for (final var tile : tiles.values()) {
                    final int offset = frame % tile.frames() * tile.height();
                    graphics.drawImage(
                            tile.image(),
                            tile.x(),
                            frame * FRAME_SIZE + tile.y(),
                            tile.x() + tile.image().getWidth(),
                            frame * FRAME_SIZE + tile.y() + tile.height(),
                            0,
                            offset,
                            tile.image().getWidth(),
                            offset + tile.height(),
                            null);
                }
        } finally {
            graphics.dispose();
        }
        final List<AnimationData> animations = new ArrayList<>(composed.animations());
        animations.add(new AnimationData(strip, 3, frames, 0));
        return new BedrockPersonaModel.Converted(
                composed.atlas(), geometry.toString(), patch.toString(), List.copyOf(animations));
    }

    private static int lcm(final int left, final int right) throws IOException {
        int a = left, b = right;
        while (b != 0) {
            final int remainder = a % b;
            a = b;
            b = remainder;
        }
        final int length = left / a * right;
        if (length > 256)
            throw new IOException("The equipped animations have incompatible lengths");
        return length;
    }

    private record Tile(BufferedImage image, int x, int y, int frames, int height) {}

    private record Surface(JsonObject geometry, Tile tile, int sideMask) {}
}

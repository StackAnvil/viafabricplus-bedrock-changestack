/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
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

package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.libs.gson.JsonArray;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.raphimc.viabedrock.protocol.model.SkinData;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;

/** Owns client textures and geometry for Bedrock player appearances. */
public final class BedrockPlayerSkins {

    private static final int MAX_TEXTURE_DIMENSION = 1024;
    private static final int MAX_PERSONA_MODELS = 64;
    private static final Map<UUID, Appearance> APPEARANCES = new HashMap<>();
    private static final Map<Identifier, UUID> PLAYER_BY_TEXTURE = new HashMap<>();
    private static volatile EntityRendererProvider.Context rendererContext;
    private static volatile long rendererEpoch;

    private BedrockPlayerSkins() {
    }

    public static void accept(final UserConnection connection, final UUID playerUuid, final SkinData skin) {
        if (skin == null || skin.skinData() == null || !supportedImage(skin.skinData())) {
            return;
        }
        Minecraft.getInstance().execute(() -> {
            if (ViaFabricPlus.api().userConnection() != connection) {
                return;
            }
            final Appearance previous = APPEARANCES.remove(playerUuid);
            if (previous != null) {
                PLAYER_BY_TEXTURE.remove(previous.bodyId);
                release(previous);
            }
            final Geometry geometry = geometry(skin);
            if (skin.persona() && geometry == null) {
                // A persona can contain a separate animated face or unsupported mesh
                // layout. Keep the Java player visible with its ordinary fallback.
                return;
            }
            final Identifier bodyId = textureId(playerUuid, "body");
            register(bodyId, skin.skinData());
            final Identifier capeId = supportedImage(skin.capeData()) ? textureId(playerUuid, "cape") : null;
            if (capeId != null) {
                register(capeId, skin.capeData());
            }
            final Identifier faceId = geometry != null && geometry.face() != null ? textureId(playerUuid, "face") : null;
            final BedrockPersonaFaceAnimation faceAnimation = faceId == null ? null
                : new BedrockPersonaFaceAnimation(geometry.face().animation(), geometry.face().model());
            if (faceAnimation != null) {
                register(faceId, faceAnimation.frame(0));
            }
            final boolean slim = "slim".equalsIgnoreCase(skin.armSize()) || geometryName(skin).toLowerCase(Locale.ROOT).contains("slim");
            final PlayerModelType modelType = slim ? PlayerModelType.SLIM : PlayerModelType.WIDE;
            final PlayerSkin playerSkin = PlayerSkin.insecure(new ClientAsset.ResourceTexture(bodyId, bodyId),
                capeId == null ? null : new ClientAsset.ResourceTexture(capeId, capeId), null, modelType);
            APPEARANCES.put(playerUuid, new Appearance(playerSkin, geometry, slim, bodyId, capeId, faceId, faceAnimation));
            PLAYER_BY_TEXTURE.put(bodyId, playerUuid);
        });
    }

    public static PlayerSkin skin(final UUID playerUuid, final PlayerSkin fallback) {
        final Appearance appearance = APPEARANCES.get(playerUuid);
        return appearance == null ? fallback : appearance.skin;
    }

    public static AvatarRenderer<?> renderer(final UUID playerUuid) {
        final Appearance appearance = APPEARANCES.get(playerUuid);
        if (appearance == null || appearance.geometry == null || rendererContext == null) {
            return null;
        }
        if (appearance.renderer == null || appearance.rendererEpoch != rendererEpoch) {
            appearance.renderer = new BedrockPlayerRenderer(rendererContext,
                BedrockGeometry.playerModel(appearance.geometry.model(), appearance.slim, appearance.geometry.meshes()), appearance.slim,
                appearance.geometry.face() == null ? null : BedrockGeometry.playerModel(
                    appearance.geometry.face().model(), appearance.slim, appearance.geometry.face().meshes()), appearance.faceId);
            appearance.rendererEpoch = rendererEpoch;
        }
        if (appearance.faceAnimation != null) {
            appearance.faceAnimation.update(appearance.faceId, System.currentTimeMillis());
        }
        return appearance.renderer;
    }

    public static AvatarRenderer<?> renderer(final PlayerSkin skin) {
        if (skin == null || skin.body() == null) {
            return null;
        }
        final UUID playerUuid = PLAYER_BY_TEXTURE.get(skin.body().id());
        return playerUuid == null ? null : renderer(playerUuid);
    }

    public static void rendererContext(final EntityRendererProvider.Context context) {
        rendererContext = context;
        rendererEpoch++;
    }

    public static void clear() {
        APPEARANCES.values().forEach(BedrockPlayerSkins::release);
        APPEARANCES.clear();
        PLAYER_BY_TEXTURE.clear();
    }

    private static void release(final Appearance appearance) {
        final var textureManager = Minecraft.getInstance().getTextureManager();
        textureManager.release(appearance.bodyId);
        if (appearance.capeId != null) {
            textureManager.release(appearance.capeId);
        }
        if (appearance.faceId != null) {
            textureManager.release(appearance.faceId);
        }
    }

    private static Identifier textureId(final UUID playerUuid, final String kind) {
        return Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "skins/" + playerUuid + '/' + kind);
    }

    private static boolean supportedImage(final BufferedImage image) {
        return image != null && image.getWidth() > 0 && image.getHeight() > 0
            && image.getWidth() <= MAX_TEXTURE_DIMENSION && image.getHeight() <= MAX_TEXTURE_DIMENSION;
    }

    private static void register(final Identifier id, final BufferedImage image) {
        final NativeImage nativeImage = new NativeImage(image.getWidth(), image.getHeight(), false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                final int argb = image.getRGB(x, y);
                final int abgr = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF);
                nativeImage.setPixelABGR(x, y, abgr);
            }
        }
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, nativeImage));
    }

    private static String geometryName(final SkinData skin) {
        return geometryName(skin.skinResourcePatch(), "default");
    }

    static String geometryName(final String resourcePatch, final String binding) {
        try {
            final var geometry = JsonParser.parseString(resourcePatch).getAsJsonObject().getAsJsonObject("geometry");
            final var name = geometry.get(binding);
            return name != null && name.isJsonPrimitive() && name.getAsJsonPrimitive().isString()
                ? name.getAsString() : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static Geometry geometry(final SkinData skin) {
        final String name = geometryName(skin);
        if (skin.persona()) {
            return personaGeometry(name, geometryName(skin.skinResourcePatch(), "animated_face"),
                skin.geometryData(), skin.skinData(), skin.animations());
        }
        if ("geometry.humanoid.custom".equalsIgnoreCase(name) || "geometry.humanoid.customSlim".equalsIgnoreCase(name)) {
            // These are Bedrock's standard Steve and Alex models. Minecraft's
            // player renderer already knows their exact UVs and overlay layout.
            return null;
        }
        if (skin.geometryData() == null || skin.geometryData().isBlank() || "null".equalsIgnoreCase(skin.geometryData())) {
            return null;
        }
        try {
            final JsonObject data = JsonParser.parseString(skin.geometryData()).getAsJsonObject();
            final List<BedrockGeometryModel> models = BedrockGeometryModel.fromJson(data);
            final BedrockGeometryModel model = models.stream().filter(value -> value.getIdentifier().equals(name)).findFirst()
                .orElseGet(() -> models.isEmpty() ? null : models.getFirst());
            return model == null ? null : new Geometry(model, Map.of(), null);
        } catch (RuntimeException e) {
            ViaFabricPlusBedrock.impl().logger().warn("Failed to parse Bedrock player geometry", e);
            return null;
        }
    }

    static Geometry personaGeometry(final String name, final String faceName, final String geometryData,
                                    final BufferedImage skinImage, final List<SkinData.AnimationData> animations) {
        if (name.isBlank() || geometryData == null || geometryData.isBlank() || !supportedImage(skinImage)) {
            return null;
        }
        try {
            final JsonObject data = JsonParser.parseString(geometryData).getAsJsonObject();
            final JsonArray models = data.getAsJsonArray("minecraft:geometry");
            if (models == null || models.isEmpty() || models.size() > MAX_PERSONA_MODELS) {
                return null;
            }
            JsonObject body = null;
            JsonObject face = null;
            // The resource patch selects the body by identifier. Other definitions
            // have no texture binding here, so only the separate animated face is used.
            for (var entry : models) {
                final JsonObject model = entry.getAsJsonObject();
                final String identifier = model.getAsJsonObject("description").get("identifier").getAsString();
                if (name.equals(identifier)) {
                    if (body != null) {
                        return null;
                    }
                    body = model.deepCopy();
                } else if (faceName.isEmpty() ? identifier.startsWith("geometry.animated_face_") : faceName.equals(identifier)) {
                    if (face != null) {
                        return null;
                    }
                    face = model.deepCopy();
                }
            }
            if (body == null) {
                return null;
            }
            final Map<String, Boolean> surfaces = new HashMap<>();
            final Map<String, JsonObject> bodyMeshes = normalizePersonaModel(body, surfaces);
            final Map<String, JsonObject> faceMeshes = face == null ? Map.of() : normalizePersonaModel(face, surfaces);
            for (String part : List.of("head", "body", "rightarm", "leftarm", "rightleg", "leftleg")) {
                if (!surfaces.getOrDefault(part, false)) {
                    return null;
                }
            }
            final BedrockGeometryModel parsedBody = parsePersonaModel(body);
            if (parsedBody.getTextureSize().getX() != skinImage.getWidth()
                || parsedBody.getTextureSize().getY() != skinImage.getHeight()) {
                return null;
            }
            BedrockGeometry.playerModel(parsedBody, false, bodyMeshes);
            // Body32x32 and Body128x128 animations do not change the geometry
            // binding. Keep the static body visible while their texture layout
            // is unsupported by this renderer.
            SkinData.AnimationData faceAnimation = null;
            for (final SkinData.AnimationData animation : animations) {
                if (animation.type() == 1) {
                    if (faceAnimation != null) {
                        return null;
                    }
                    faceAnimation = animation;
                }
            }
            if (face == null) {
                return faceAnimation == null ? new Geometry(parsedBody, Map.copyOf(bodyMeshes), null) : null;
            }
            if (faceAnimation == null || !supportedImage(faceAnimation.image())) {
                return null;
            }
            final BedrockGeometryModel parsedFace = parsePersonaModel(face);
            BedrockGeometry.playerModel(parsedFace, false, faceMeshes);
            try {
                new BedrockPersonaFaceAnimation(faceAnimation, parsedFace);
            } catch (IllegalArgumentException e) {
                return null;
            }
            return new Geometry(parsedBody, Map.copyOf(bodyMeshes),
                new Face(parsedFace, Map.copyOf(faceMeshes), faceAnimation));
        } catch (RuntimeException e) {
            ViaFabricPlusBedrock.impl().logger().warn("Failed to parse Bedrock persona geometry", e);
            return null;
        }
    }

    private static Map<String, JsonObject> normalizePersonaModel(final JsonObject model, final Map<String, Boolean> surfaces) {
        final Map<String, JsonObject> meshes = new HashMap<>();
        for (var entry : model.getAsJsonArray("bones")) {
            final JsonObject bone = entry.getAsJsonObject();
            final String boneName = bone.get("name").getAsString();
            if (!bone.has("pivot")) {
                bone.add("pivot", zeroVector());
            }
            if (!bone.has("rotation")) {
                bone.add("rotation", zeroVector());
            }
            if (bone.has("poly_mesh")) {
                meshes.put(boneName, bone.getAsJsonObject("poly_mesh"));
            }
            if (bone.has("cubes")) {
                for (var cubeEntry : bone.getAsJsonArray("cubes")) {
                    final JsonObject cube = cubeEntry.getAsJsonObject();
                    if (!cube.has("pivot")) {
                        cube.add("pivot", bone.getAsJsonArray("pivot").deepCopy());
                    }
                    if (!cube.has("rotation")) {
                        cube.add("rotation", zeroVector());
                    }
                }
            }
            final boolean hasSurface = bone.has("poly_mesh") || bone.has("cubes") && !bone.getAsJsonArray("cubes").isEmpty();
            surfaces.merge(boneName.toLowerCase(Locale.ROOT).replace("_", ""), hasSurface, Boolean::logicalOr);
        }
        return meshes;
    }

    private static BedrockGeometryModel parsePersonaModel(final JsonObject model) {
        final JsonObject normalized = new JsonObject();
        final JsonArray selected = new JsonArray();
        selected.add(model);
        normalized.add("minecraft:geometry", selected);
        return BedrockGeometryModel.fromJson(normalized).getFirst();
    }

    private static JsonArray zeroVector() {
        final JsonArray vector = new JsonArray();
        vector.add(0);
        vector.add(0);
        vector.add(0);
        return vector;
    }

    record Geometry(BedrockGeometryModel model, Map<String, JsonObject> meshes, Face face) {
    }

    record Face(BedrockGeometryModel model, Map<String, JsonObject> meshes, SkinData.AnimationData animation) {
    }

    private static final class Appearance {
        private final PlayerSkin skin;
        private final Geometry geometry;
        private final boolean slim;
        private final Identifier bodyId;
        private final Identifier capeId;
        private final Identifier faceId;
        private final BedrockPersonaFaceAnimation faceAnimation;
        private AvatarRenderer<?> renderer;
        private long rendererEpoch;

        private Appearance(final PlayerSkin skin, final Geometry geometry, final boolean slim,
                           final Identifier bodyId, final Identifier capeId, final Identifier faceId,
                           final BedrockPersonaFaceAnimation faceAnimation) {
            this.skin = skin;
            this.geometry = geometry;
            this.slim = slim;
            this.bodyId = bodyId;
            this.capeId = capeId;
            this.faceId = faceId;
            this.faceAnimation = faceAnimation;
        }
    }

}

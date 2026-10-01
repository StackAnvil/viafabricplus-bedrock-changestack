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
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockClassicAssets;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockClassicOptions;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockEmotePlayback;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemAnimation;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.libs.gson.JsonArray;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.DataValues;
import net.raphimc.viabedrock.protocol.model.SkinData;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Owns client textures and geometry for Bedrock player appearances. */
public final class BedrockPlayerSkins {

    private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus Bedrock");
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
            install(playerUuid, skin);
        });
    }

    /** Creates a private menu appearance. Call and close it on the Minecraft thread. */
    public static Preview preview(final SkinData skin) throws IOException {
        if (skin == null || skin.skinData() == null || !supportedImage(skin.skinData())) {
            throw new IllegalArgumentException("Invalid skin preview");
        }
        final UUID id = UUID.randomUUID();
        final PlayerSkin installed = install(id, skin);
        if (installed == null) throw new IOException("The skin preview geometry is unsupported");
        return new Preview(id, installed);
    }

    public record Preview(UUID id, PlayerSkin skin) implements AutoCloseable {
        public void play(final BedrockBoneAnimation animation) {
            final Appearance appearance = APPEARANCES.get(this.id);
            if (appearance != null) appearance.playback = new PreviewPlayback(animation, animation.playback(), System.nanoTime());
        }

        public void stop() {
            final Appearance appearance = APPEARANCES.get(this.id);
            if (appearance != null) appearance.playback = null;
        }

        @Override
        public void close() {
            final Appearance appearance = APPEARANCES.remove(this.id);
            if (appearance != null) {
                PLAYER_BY_TEXTURE.remove(appearance.bodyId);
                release(appearance);
            }
        }
    }

    private static PlayerSkin install(final UUID playerUuid, final SkinData skin) {
        final Appearance previous = APPEARANCES.remove(playerUuid);
        if (previous != null) {
            PLAYER_BY_TEXTURE.remove(previous.bodyId);
            release(previous);
        }
        final Geometry geometry = geometry(skin);
        if (skin.persona() && geometry == null) {
            // A persona can contain a separate animated face or unsupported mesh
            // layout. Keep the Java player visible with its ordinary fallback.
            return null;
        }
        final Identifier bodyId = textureId(playerUuid, "body");
        register(bodyId, skin.skinData());
        final Identifier capeId =
                supportedImage(skin.capeData()) ? textureId(playerUuid, "cape") : null;
        if (capeId != null) {
            register(capeId, skin.capeData());
        }
        final List<AnimatedSurface> surfaces = new ArrayList<>();
        if (geometry != null) {
            for (final Surface surface : geometry.surfaces()) {
                final Identifier id =
                        textureId(playerUuid, "animation_" + surface.animation().type());
                final BedrockSkinAnimation animation = new BedrockSkinAnimation(surface.animation(), surface.model());
                register(id, animation.frame(0));
                surfaces.add(new AnimatedSurface(surface, id, animation));
            }
        }
        final boolean slim =
                "slim".equalsIgnoreCase(skin.armSize())
                        || geometryName(skin).toLowerCase(Locale.ROOT).contains("slim");
        final PlayerModelType modelType = slim ? PlayerModelType.SLIM : PlayerModelType.WIDE;
        final PlayerSkin playerSkin =
                PlayerSkin.insecure(
                        new ClientAsset.ResourceTexture(bodyId, bodyId),
                        capeId == null ? null : new ClientAsset.ResourceTexture(capeId, capeId),
                        null,
                        modelType);
        final Appearance appearance =
                new Appearance(
                        playerSkin,
                        geometry,
                        slim,
                        bodyId,
                        capeId,
                        List.copyOf(surfaces),
                        options(skin));
        if (!skin.persona() && !appearance.options.animations().isEmpty()) {
            appearance.actor =
                    BedrockClassicAssets.animations(
                            appearance.options, ViaFabricPlusBedrock.impl().account().get());
            appearance.actor.whenComplete(
                    (_, error) -> {
                        if (error != null)
                            LOGGER.warn("Could not load classic skin animations", error);
                    });
        }
        APPEARANCES.put(playerUuid, appearance);
        PLAYER_BY_TEXTURE.put(bodyId, playerUuid);
        return playerSkin;
    }

    public static PlayerSkin skin(final UUID playerUuid, final PlayerSkin fallback) {
        final Appearance appearance = APPEARANCES.get(playerUuid);
        return appearance == null ? fallback : appearance.skin;
    }

    /** Returns options belonging to this installed skin, including standard player models. */
    public static BedrockClassicOptions options(final PlayerSkin skin) {
        if (skin == null || skin.body() == null) return BedrockClassicOptions.EMPTY;
        final UUID id = PLAYER_BY_TEXTURE.get(skin.body().id());
        final Appearance appearance = id == null ? null : APPEARANCES.get(id);
        return appearance == null ? BedrockClassicOptions.EMPTY : appearance.options;
    }

    private static BedrockClassicOptions options(final SkinData skin) {
        if (skin.skinResourcePatch() == null || skin.skinResourcePatch().isBlank())
            return BedrockClassicOptions.EMPTY;
        try {
            return BedrockClassicOptions.read(com.google.gson.JsonParser.parseString(skin.skinResourcePatch()).getAsJsonObject());
        } catch (IOException | RuntimeException e) {
            ViaFabricPlusBedrock.impl().logger().warn("Failed to parse Bedrock skin options", e);
            return BedrockClassicOptions.EMPTY;
        }
    }

    public static AvatarRenderer<?> renderer(final UUID playerUuid) {
        final Appearance appearance = APPEARANCES.get(playerUuid);
        final Geometry geometry = geometry(appearance, BedrockEmotePlayback.playing(playerUuid) || actor(appearance) != null);
        if (appearance == null || geometry == null || rendererContext == null) {
            return null;
        }
        if (appearance.renderer == null || appearance.rendererEpoch != rendererEpoch) {
            final var surfaces = appearance.surfaces.stream().map(surface -> new BedrockPlayerRenderer.Surface(
                BedrockGeometry.playerModel(surface.geometry().model(), appearance.slim, surface.geometry().meshes()),
                surface.texture())).toList();
            appearance.renderer = new BedrockPlayerRenderer(rendererContext,
                BedrockGeometry.playerModel(geometry.model(), appearance.slim, geometry.meshes()),
                appearance.slim, surfaces);
            appearance.rendererEpoch = rendererEpoch;
        }
        return appearance.renderer;
    }

    private static Geometry geometry(final Appearance appearance, final boolean animated) {
        if (appearance == null) return null;
        if (appearance.geometry != null) return appearance.geometry;
        if (!animated) return null;
        if (appearance.standardGeometry == null) {
            final var definitions =
                    BedrockProtocol.MAPPINGS
                            .getBedrockSkinPacks()
                            .get(DataValues.VANILLA_SKIN_PACK_KEY)
                            .content()
                            .getSortedJson("geometry.json");
            final String name = "geometry.humanoid.custom" + (appearance.slim ? "Slim" : "");
            final var model =
                    BedrockGeometryModel.fromJson(definitions).stream()
                            .filter(value -> value.getIdentifier().equals(name))
                            .findFirst()
                            .orElse(null);
            if (model != null)
                appearance.standardGeometry = new Geometry(model, Map.of(), List.of());
        }
        return appearance.standardGeometry;
    }

    private static BedrockActorAnimation.Playback actor(final Appearance appearance) {
        if (appearance == null
                || appearance.actor == null
                || !appearance.actor.isDone()
                || appearance.actor.isCompletedExceptionally()) return null;
        if (appearance.actorPlayback == null)
            appearance.actorPlayback = appearance.actor.join().playback();
        return appearance.actorPlayback;
    }

    /** Samples the native actor graph once for the body and all of its attached surfaces. */
    public static Map<String, BedrockBoneAnimation.Transform> pose(
            final Avatar entity, final AvatarRenderState state) {
        final var emote = BedrockEmotePlayback.sample(entity.getUUID(), entity.position());
        if (!emote.isEmpty()) return emote;
        final Appearance appearance = APPEARANCES.get(entity.getUUID());
        final var actor = actor(appearance);
        if (actor == null) return Map.of();
        final Map<String, Object> queries = new HashMap<>();
        queries.put("life_time", state.ageInTicks / 20F);
        queries.put("is_alive", entity.isAlive());
        queries.put("is_on_ground", entity.onGround());
        queries.put("is_sneaking", state.isCrouching);
        queries.put("is_sleeping", entity.isSleeping());
        queries.put("is_riding", state.isPassenger);
        queries.put("is_swimming", state.isVisuallySwimming);
        queries.put("is_gliding", state.isFallFlying);
        queries.put(
                "is_charging",
                BedrockPlayerActorState.isCharging(
                        ViaFabricPlus.api().userConnection(), entity.getUUID()));
        queries.put("blocking", entity.isBlocking());
        queries.put("target_x_rotation", state.xRot);
        queries.put("target_y_rotation", state.yRot);
        queries.put("body_y_rotation", state.bodyRot);
        queries.put("modified_distance_moved", state.walkAnimationPos);
        queries.put("modified_move_speed", state.walkAnimationSpeed);
        queries.put(
                "sleep_rotation",
                state.bedOrientation == null ? 0F : state.bedOrientation.toYRot());
        queries.put("cape_flap_amount", Math.clamp(state.capeFlap / 32F, 0, 1));
        final boolean mainRight = entity.getMainArm() == HumanoidArm.RIGHT;
        queries.putAll(
                new BedrockItemAnimation(
                        item(entity.getMainHandItem(), entity),
                        item(entity.getOffhandItem(), entity),
                        item(mainRight ? state.rightHandItemStack : state.leftHandItemStack, entity),
                        item(mainRight ? state.leftHandItemStack : state.rightHandItemStack, entity),
                        entity.getUseItemRemainingTicks())
                        .queries());
        queries.put("is_using_item", entity.isUsingItem());
        queries.put(
                "position_delta",
                (BedrockActorAnimation.Query)
                        arguments ->
                                switch (arguments.isEmpty()
                                        ? 0
                                        : ((Number) arguments.getFirst()).intValue()) {
                                    case 0 -> entity.getX() - entity.xo;
                                    case 1 -> entity.getY() - entity.yo;
                                    case 2 -> entity.getZ() - entity.zo;
                                    default -> 0D;
                                });
        final Map<String, Float> variables = new HashMap<>();
        final ItemStack useItem = entity.getUseItem();
        final ItemStack carriedItem = entity.getMainHandItem();
        variables.putAll(
                new BedrockItemAnimation.Use(
                        item(useItem, entity),
                        item(carriedItem, entity),
                        entity.getUseItemRemainingTicks(),
                        action(carriedItem.getUseAnimation()))
                        .variables());
        variables.put("attack_time", state.swingAnimation);
        variables.put("player_x_rotation", state.xRot);
        variables.put("player_y_rotation", state.yRot);
        variables.put("gliding_speed_value", Math.max(1, state.speedValue));
        variables.put(
                "is_holding_right",
                state.rightHandItemStack == null || state.rightHandItemStack.isEmpty() ? 0F : 1F);
        variables.put(
                "is_holding_left",
                state.leftHandItemStack == null || state.leftHandItemStack.isEmpty() ? 0F : 1F);
        variables.put("swim_amount", state.swimAmount);
        variables.put("leftarmswim_amount", state.swimAmount);
        variables.put("rightarmswim_amount", state.swimAmount);
        variables.put("bob_animation", 1F);
        variables.put("is_first_person", 0F);
        variables.put("is_paperdoll", 0F);
        variables.put("map_face_icon", 0F);
        return actor.sample(
                (System.nanoTime() - appearance.started) / 1_000_000_000F,
                new BedrockActorAnimation.Frame(queries, variables));
    }

    private static BedrockItemAnimation.Action action(final ItemUseAnimation animation) {
        return switch (animation) {
            case TRIDENT -> BedrockItemAnimation.Action.TRIDENT;
            case SPYGLASS -> BedrockItemAnimation.Action.SPYGLASS;
            case TOOT_HORN -> BedrockItemAnimation.Action.GOAT_HORN;
            case BRUSH -> BedrockItemAnimation.Action.BRUSH;
            default -> BedrockItemAnimation.Action.OTHER;
        };
    }

    private static BedrockItemAnimation.Item item(final ItemStack stack, final Avatar entity) {
        if (stack == null || stack.isEmpty()) return BedrockItemAnimation.Item.EMPTY;
        return new BedrockItemAnimation.Item(
                BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(),
                stack.getUseDuration(entity),
                CrossbowItem.isCharged(stack));
    }

    public static AvatarRenderer<?> renderer(final PlayerSkin skin, final float ageInTicks) {
        if (skin == null || skin.body() == null) {
            return null;
        }
        final UUID playerUuid = PLAYER_BY_TEXTURE.get(skin.body().id());
        if (playerUuid == null) return null;
        final AvatarRenderer<?> renderer = renderer(playerUuid);
        final Appearance appearance = APPEARANCES.get(playerUuid);
        if (renderer != null) {
            for (final AnimatedSurface surface : appearance.surfaces) {
                surface.animation().update(surface.texture(), ageInTicks / 20F);
            }
        }
        return renderer;
    }

    public static Model.Simple previewModel(final Identifier texture) {
        final UUID id = PLAYER_BY_TEXTURE.get(texture);
        final Appearance appearance = id == null ? null : APPEARANCES.get(id);
        final var actor = actor(appearance);
        final Geometry geometry =
                geometry(
                        appearance,
                        actor != null || appearance != null && appearance.playback != null);
        if (appearance == null || geometry == null) return null;
        if (appearance.previewModel == null)
            appearance.previewModel =
                    BedrockGeometry.animatedModel(geometry.model(), geometry.meshes());
        appearance.previewPose = Map.of();
        if (actor != null) {
            final Map<String, Float> variables =
                    Map.of(
                            "is_paperdoll",
                            1F,
                            "is_first_person",
                            0F,
                            "map_face_icon",
                            0F,
                            "gliding_speed_value",
                            1F);
            appearance.previewPose =
                    actor.sample(
                            (System.nanoTime() - appearance.started) / 1_000_000_000F,
                            new BedrockActorAnimation.Frame(Map.of("is_alive", true), variables));
        }
        if (appearance.playback != null) {
            final PreviewPlayback playback = appearance.playback;
            final float elapsed = (System.nanoTime() - playback.started()) / 1_000_000_000F;
            final var pose = playback.sample().sample(elapsed, Map.of());
            if (playback.sample().stopped()) {
                appearance.playback = null;
            } else if (!pose.isEmpty()) appearance.previewPose = pose;
        }
        appearance.previewModel.pose(appearance.previewPose);
        return appearance.previewModel.model();
    }

    /** Supplies the additional animated surfaces in the same pose as a menu's primary skin. */
    public static List<PreviewSurface> previewSurfaces(final Identifier texture) {
        final UUID id = PLAYER_BY_TEXTURE.get(texture);
        final Appearance appearance = id == null ? null : APPEARANCES.get(id);
        if (appearance == null || appearance.surfaces.isEmpty()) return List.of();
        if (appearance.previewSurfaces == null)
            appearance.previewSurfaces = appearance.surfaces.stream().map(surface -> new PreviewSurface(
                BedrockGeometry.animatedModel(surface.geometry().model(), surface.geometry().meshes()),
                surface.texture())).toList();
        final float lifeTime = (System.nanoTime() - appearance.started) / 1_000_000_000F;
        for (final AnimatedSurface surface : appearance.surfaces) surface.animation().update(surface.texture(), lifeTime);
        for (final PreviewSurface surface : appearance.previewSurfaces) surface.animatedModel().pose(appearance.previewPose);
        return appearance.previewSurfaces;
    }

    public record PreviewSurface(BedrockAnimatedModel animatedModel, Identifier texture) {
        public Model.Simple model() { return this.animatedModel.model(); }
    }

    private record PreviewPlayback(BedrockBoneAnimation animation, BedrockBoneAnimation.Playback sample, long started) {}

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
        for (final AnimatedSurface surface : appearance.surfaces) {
            textureManager.release(surface.texture());
        }
    }

    private static Identifier textureId(final UUID playerUuid, final String kind) {
        return Identifier.fromNamespaceAndPath(
                "viafabricplus-bedrock", "skins/" + playerUuid + '/' + kind);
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
            final var geometry =
                    JsonParser.parseString(resourcePatch)
                            .getAsJsonObject()
                            .getAsJsonObject("geometry");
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
            return personaGeometry(name, Map.of(
                1, geometryName(skin.skinResourcePatch(), "animated_face"),
                2, geometryName(skin.skinResourcePatch(), "animated_32x32"),
                3, geometryName(skin.skinResourcePatch(), "animated_128x128")),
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
            return model == null ? null : new Geometry(model, Map.of(), List.of());
        } catch (RuntimeException e) {
            LOGGER.warn("Failed to parse Bedrock player geometry", e);
            return null;
        }
    }

    static Geometry personaGeometry(final String name, final String faceName, final String geometryData,
                                    final BufferedImage skinImage, final List<SkinData.AnimationData> animations) {
        return personaGeometry(name, Map.of(1, faceName), geometryData, skinImage, animations);
    }

    static Geometry personaGeometry(final String name, final Map<Integer, String> bindings, final String geometryData,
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
            final Map<Integer, JsonObject> animatedModels = new HashMap<>();
            for (final var entry : models) {
                final JsonObject model = entry.getAsJsonObject();
                final String identifier =
                        model.getAsJsonObject("description").get("identifier").getAsString();
                if (name.equals(identifier)) {
                    if (body != null) {
                        return null;
                    }
                    body = model.deepCopy();
                    continue;
                }
                for (int type = 1; type <= 3; type++) {
                    final String binding = bindings.get(type);
                    final String prefix = switch (type) {
                        case 1 -> "geometry.animated_face_";
                        case 2 -> "geometry.animated_32x32_";
                        default -> "geometry.animated_128x128_";
                    };
                    final boolean selected = binding == null || type == 1 && binding.isEmpty()
                        ? identifier.startsWith(prefix) : binding.equals(identifier);
                    if (selected && animatedModels.put(type, model.deepCopy()) != null) {
                        return null;
                    }
                }
            }
            if (body == null) {
                return null;
            }
            final Map<Integer, SkinData.AnimationData> animationByType = new HashMap<>();
            for (final var animation : animations) {
                if (animation.type() >= 1 && animation.type() <= 3
                    && animationByType.put(animation.type(), animation) != null) {
                    return null;
                }
            }
            final Map<String, Boolean> coverage = new HashMap<>();
            final Map<String, JsonObject> bodyMeshes = normalizePersonaModel(body, coverage);
            final List<Surface> surfaces = new ArrayList<>();
            for (int type = 1; type <= 3; type++) {
                final JsonObject model = animatedModels.get(type);
                final var animation = animationByType.get(type);
                if (model == null) {
                    if (type == 1 && animation != null
                            || !bindings.getOrDefault(type, "").isEmpty()) {
                        return null;
                    }
                    continue;
                }
                if (animation == null) {
                    return null;
                }
                BedrockSkinAnimation.normalizeGeometry(model, animation);
                final Map<String, JsonObject> meshes = normalizePersonaModel(model, coverage);
                final BedrockGeometryModel parsed = parsePersonaModel(model);
                new BedrockSkinAnimation(animation, parsed);
                BedrockGeometry.playerModel(parsed, false, meshes);
                surfaces.add(new Surface(parsed, Map.copyOf(meshes), animation));
            }
            for (final String part :
                    List.of("head", "body", "rightarm", "leftarm", "rightleg", "leftleg")) {
                if (!coverage.getOrDefault(part, false)) {
                    return null;
                }
            }
            final BedrockGeometryModel parsedBody = parsePersonaModel(body);
            if (parsedBody.getTextureSize().getX() != skinImage.getWidth()
                || parsedBody.getTextureSize().getY() != skinImage.getHeight()) {
                return null;
            }
            BedrockGeometry.playerModel(parsedBody, false, bodyMeshes);
            return new Geometry(parsedBody, Map.copyOf(bodyMeshes), List.copyOf(surfaces));
        } catch (RuntimeException e) {
            LOGGER.warn("Failed to parse Bedrock persona geometry", e);
            return null;
        }
    }

    private static Map<String, JsonObject> normalizePersonaModel(final JsonObject model, final Map<String, Boolean> surfaces) {
        final Map<String, JsonObject> meshes = new HashMap<>();
        final Map<String, JsonObject> bones = new HashMap<>();
        for (final var entry : model.getAsJsonArray("bones")) {
            final JsonObject bone = entry.getAsJsonObject();
            bones.put(bone.get("name").getAsString(), bone);
        }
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
            final boolean hasSurface =
                    bone.has("poly_mesh")
                            || bone.has("cubes") && !bone.getAsJsonArray("cubes").isEmpty();
            JsonObject ancestor = bone;
            for (int depth = 0; ancestor != null && depth <= bones.size(); depth++) {
                final String part =
                        ancestor.get("name")
                                .getAsString()
                                .toLowerCase(Locale.ROOT)
                                .replace("_", "");
                surfaces.merge(part, hasSurface, Boolean::logicalOr);
                ancestor =
                        ancestor.has("parent")
                                ? bones.get(ancestor.get("parent").getAsString())
                                : null;
            }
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

    record Geometry(BedrockGeometryModel model, Map<String, JsonObject> meshes, List<Surface> surfaces) {
        Surface face() {
            return this.surfaces.stream().filter(surface -> surface.animation().type() == 1).findFirst().orElse(null);
        }
    }

    record Surface(BedrockGeometryModel model, Map<String, JsonObject> meshes, SkinData.AnimationData animation) {
    }

    private record AnimatedSurface(Surface geometry, Identifier texture, BedrockSkinAnimation animation) {
    }

    private static final class Appearance {
        private final PlayerSkin skin;
        private final long started = System.nanoTime();
        private final Geometry geometry;
        private Geometry standardGeometry;
        private CompletableFuture<BedrockActorAnimation> actor;
        private BedrockActorAnimation.Playback actorPlayback;
        private final boolean slim;
        private final Identifier bodyId;
        private final Identifier capeId;
        private final BedrockClassicOptions options;
        private final List<AnimatedSurface> surfaces;
        private AvatarRenderer<?> renderer;
        private BedrockAnimatedModel previewModel;
        private PreviewPlayback playback;
        private Map<String, BedrockBoneAnimation.Transform> previewPose = Map.of();
        private List<PreviewSurface> previewSurfaces;
        private long rendererEpoch;

        private Appearance(final PlayerSkin skin, final Geometry geometry, final boolean slim,
                           final Identifier bodyId, final Identifier capeId, final List<AnimatedSurface> surfaces, final BedrockClassicOptions options) {
            this.skin = skin;
            this.geometry = geometry;
            this.slim = slim;
            this.bodyId = bodyId;
            this.capeId = capeId;
            this.options = options;
            this.surfaces = surfaces;
        }
    }

}

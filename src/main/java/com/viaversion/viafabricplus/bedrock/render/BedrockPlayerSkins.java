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
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import net.minecraft.network.Connection;
import net.raphimc.viabedrock.api.model.NativeSkinAssembler;
import net.raphimc.viabedrock.api.model.NativeSkinFragment;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockParticleAttachment;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockParticleQueries;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockClassicAssets;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockPlayerAnimations;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockClassicOptions;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockEmotePlayback;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockPlayerControllers;
import com.viaversion.viaversion.libs.gson.JsonArray;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.material.FogType;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.rewriter.ItemDataRewriter;
import net.raphimc.viabedrock.protocol.model.ItemAnimationData;
import net.minecraft.world.entity.EquipmentSlot;
import net.raphimc.viabedrock.protocol.data.DataValues;
import net.raphimc.viabedrock.protocol.model.SkinData;
import net.raphimc.viabedrock.api.model.NativeActorMessage;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;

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
import java.util.Set;
import java.util.UUID;

/** Owns client textures and geometry for Bedrock player appearances. */
public final class BedrockPlayerSkins {

    private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus Bedrock");
    private static final int MAX_TEXTURE_DIMENSION = 1024;
    private static final int MAX_PERSONA_MODELS = 64;
    private static final Map<UUID, Appearance> APPEARANCES = new HashMap<>();
    private static final Map<Identifier, UUID> PLAYER_BY_TEXTURE = new HashMap<>();
    private static final NativeSkinAssembler SKIN_ASSEMBLER = new NativeSkinAssembler();
    private static Connection skinConnection;
    private static volatile EntityRendererProvider.Context rendererContext;
    private static volatile long rendererEpoch;
    private static FirstPersonFrame firstPersonFrame;
    private static ResourcePackStorage cachedServerPacks;
    private static ServerResources cachedServerResources;

    private BedrockPlayerSkins() {
    }

    /** Accepts the same complete skin transport from direct connections and ViaProxy. */
    public static void accept(final Connection connection, final NativeSkinFragment fragment) {
        Minecraft.getInstance().execute(() -> {
            if (!isCurrent(connection)) return;
            if (skinConnection != connection) {
                SKIN_ASSEMBLER.clear();
                skinConnection = connection;
            }
            try {
                final SkinData skin = SKIN_ASSEMBLER.accept(fragment);
                if (skin != null) {
                    final UUID id = fragment.localPlayer()
                            ? Minecraft.getInstance().getConnection().getLocalGameProfile().id() : fragment.player();
                    accept(connection, id, skin);
                }
            } catch (RuntimeException e) {
                SKIN_ASSEMBLER.clear();
                ViaFabricPlusBedrock.impl().logger().warn("Could not receive native player skin", e);
            }
        });
    }

    /** Installs a received or locally selected skin only in the connection that supplied it. */
    public static void accept(final Connection connection, final UUID playerUuid, final SkinData skin) {
        if (skin == null || skin.skinData() == null || !supportedImage(skin.skinData())) {
            return;
        }
        Minecraft.getInstance().execute(() -> {
            if (isCurrent(connection)) install(playerUuid, skin);
        });
    }

    private static boolean isCurrent(final Connection connection) {
        final var listener = Minecraft.getInstance().getConnection();
        return connection.isConnected() && listener != null && listener.getConnection() == connection;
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
        final BufferedImage headImage = BedrockSkinImages.javaHeadTexture(skin.skinData(), geometry == null ? null : geometry.model());
        final Identifier headId = headImage == skin.skinData() ? bodyId : textureId(playerUuid, "head");
        if (!headId.equals(bodyId)) register(headId, headImage);
        final Identifier capeId = supportedImage(skin.capeData()) ? textureId(playerUuid, "cape") : null;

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
                        headId.equals(bodyId) ? playerSkin : PlayerSkin.insecure(
                                new ClientAsset.ResourceTexture(headId, headId), null, null, modelType),
                        headId,
                        geometry,
                        slim,
                        bodyId,
                        capeId,
                        List.copyOf(surfaces),
                        options(skin));
        final var animations = BedrockClassicAssets.animations(appearance.options);
        appearance.animations = new BedrockPlayerAnimations(animations);
        animations.whenComplete((_, error) -> {
            if (error != null) LOGGER.warn("Could not load native player animations", error);
        });
        APPEARANCES.put(playerUuid, appearance);

        PLAYER_BY_TEXTURE.put(bodyId, playerUuid);
        return playerSkin;
    }

    public static PlayerSkin skin(final UUID playerUuid, final PlayerSkin fallback) {
        final Appearance appearance = APPEARANCES.get(playerUuid);
        return appearance == null ? fallback : appearance.skin;
    }

    /** Supplies the square layout sampled by Java player glyphs and skull models. */
    public static PlayerSkin headSkin(final UUID playerUuid, final PlayerSkin fallback) {
        final Appearance appearance = APPEARANCES.get(playerUuid);
        return appearance == null ? fallback : appearance.headSkin;
    }

    public static boolean hasInstalledSkins() {
        return !APPEARANCES.isEmpty();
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
        final ResourcePackStorage packs = serverPacks();
        final ServerResources resources = serverResources(packs);
        final boolean serverPlayer = resources != null && resources.override();
        final boolean graphActive = resources != null;
        if (appearance != null && (appearance.serverPacks != packs || appearance.serverGraphActive != graphActive)) {
            appearance.releaseServerTextures();
            appearance.serverPacks = packs;
            appearance.serverMaterials = serverPlayer ? BedrockActorMaterialDefinitions.load(packs) : null;
            appearance.serverGraphActive = graphActive;
            appearance.serverControllers = null;
            appearance.serverSelection = null;
            appearance.serverActor = null;
            appearance.renderer = null;
            if (serverPlayer) {
                final var definition = packs.getEntities().get("minecraft:player");
                appearance.serverControllers = new BedrockPlayerControllers(definition.entityData(), packs.getRenderControllers().renderControllers(), resources.uvAnimations());
            }
            if (graphActive && resources.graph() != null) {
                try {
                    appearance.serverActor = BedrockActorAnimation.serverPlayer(packs, appearance.options).playback();
                } catch (IOException invalid) { LOGGER.warn("Could not load native skin animation aliases", invalid); }
            }
        }
        final Geometry geometry = geometry(appearance, serverPlayer || BedrockEmotePlayback.playing(playerUuid) || actor(appearance) != null);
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

    private static ResourcePackStorage serverPacks() {
        return com.viaversion.viafabricplus.bedrock.appearance.BedrockEntityResources.get(BedrockActorResources.get(), "minecraft:player");
    }

    private static ServerResources serverResources(final ResourcePackStorage packs) {
        if (cachedServerPacks == packs) return cachedServerResources;
        cachedServerPacks = packs;
        cachedServerResources = null;
        if (packs == null || packs.getEntities() == null || packs.getEntities().get("minecraft:player") == null) return null;
        boolean override = false;
        for (final var pack : packs.getPackStackTopToBottom()) {
            if (!packs.isServerPack(pack)) continue;
            if (!pack.content().getFilesDeep("animations/", ".json").isEmpty()
                    || !pack.content().getFilesDeep("animation_controllers/", ".json").isEmpty()
                    || !pack.content().getFilesDeep("render_controllers/", ".json").isEmpty()) override = true;
            for (final String path : pack.content().getFilesDeep("entity/", ".json")) {
                final JsonObject entity = pack.content().getJson(path).getAsJsonObject("minecraft:client_entity");
                if (entity != null && "minecraft:player".equals(entity.getAsJsonObject("description").get("identifier").getAsString())) override = true;
            }
        }

        BedrockActorAnimation graph = null;
        try {
            graph = BedrockActorAnimation.serverPlayer(packs);
        } catch (IOException e) {
            LOGGER.warn("Could not load the server's player animation graph", e);
        }
        cachedServerResources = new ServerResources(override ? uvAnimations(packs) : Map.of(), graph, override);
        return cachedServerResources;
    }

    private record ServerResources(Map<String, BedrockPlayerControllers.UvAnimation> uvAnimations, BedrockActorAnimation graph, boolean override) {}

    private static Map<String, BedrockPlayerControllers.UvAnimation> uvAnimations(final ResourcePackStorage packs) {
        final Map<String, BedrockPlayerControllers.UvAnimation> result = new HashMap<>();
        for (final var pack : packs.getPackStackBottomToTop()) {
            for (final String path : pack.content().getFilesDeep("render_controllers/", ".json")) {
                final JsonObject controllers = pack.content().getJson(path).getAsJsonObject("render_controllers");
                if (controllers == null) continue;
                for (final var entry : controllers.entrySet()) {
                    final JsonObject uv = entry.getValue().getAsJsonObject().getAsJsonObject("uv_anim");
                    if (uv == null) { result.remove(entry.getKey()); continue; }
                    final JsonArray offset = uv.getAsJsonArray("offset"), scale = uv.getAsJsonArray("scale");
                    if (offset != null && offset.size() == 2 && scale != null && scale.size() == 2)
                        result.put(entry.getKey(), new BedrockPlayerControllers.UvAnimation(offset.get(0).getAsString(), offset.get(1).getAsString(), scale.get(0).getAsString(), scale.get(1).getAsString()));
                }
            }
        }
        return Map.copyOf(result);
    }

    private static Appearance appearance(final PlayerSkin skin) {
        final UUID id = skin == null || skin.body() == null ? null : PLAYER_BY_TEXTURE.get(skin.body().id());
        return id == null ? null : APPEARANCES.get(id);
    }

    private static BedrockPlayerControllers.Selection serverSelection(final AvatarRenderState state) {
        final Appearance appearance = appearance(state.skin);
        if (appearance == null || appearance.serverControllers == null) return null;
        final UUID player = PLAYER_BY_TEXTURE.get(appearance.bodyId);
        final var actor = BedrockActorState.state(player);
        final var gui = BedrockGuiActorContext.frame(state);
        if (gui != null && gui.selection() != null) return gui.selection();
        if (gui == null && appearance.serverSelection != null && appearance.selectionAge == state.ageInTicks && appearance.selectionActor == actor) return appearance.serverSelection;
        try {
            final Map<String, Object> queries = new HashMap<>();
            queries.put("mark_variant", actor == null ? 0 : actor.markVariant());
            queries.put("variant", actor == null ? 0 : actor.variant());
            queries.put("is_sneaking", state.isCrouching);
            queries.put("is_gliding", state.isFallFlying);
            queries.put("is_swimming", state.isVisuallySwimming);
            queries.put("is_riding", state.isPassenger);
            queries.put("is_alive", true);
            queries.put("target_x_rotation", state.xRot);
            queries.put("head_x_rotation", BedrockPlayerQueries.headPitch(state.xRot));
            queries.put("target_y_rotation", gui == null ? state.yRot : gui.yaw());
            queries.put("modified_move_speed", state.walkAnimationSpeed);
            queries.put("modified_distance_moved", state.walkAnimationPos);
            if (gui != null) queries.put("is_in_ui", true);
            final var selection = appearance.serverControllers.select(state.ageInTicks / 20F,
                    actor == null ? Map.of() : actor.properties(), queries,
                    Map.of("is_first_person", 0F, "is_paperdoll", 0F, "map_face_icon", 0F, "attack_time", state.swingAnimation,
                            "player_x_rotation", state.xRot, "player_y_rotation", gui == null ? state.yRot : gui.yaw(), "gliding_speed_value", Math.max(1, state.speedValue)));
            if (gui != null) { gui.selection(selection); return selection; }
            appearance.serverSelection = selection;
            appearance.selectionAge = state.ageInTicks;
            appearance.selectionActor = actor;
            return appearance.serverSelection;
        } catch (IOException | RuntimeException e) {
            if (!appearance.controllerError) LOGGER.warn("Could not evaluate the server's player render controllers", e);
            appearance.controllerError = true;
            return null;
        }
    }

    public static boolean serverBodyVisible(final AvatarRenderState state) {
        final var selection = serverSelection(state);
        return selection == null || selection.bodyVisible();
    }

    static List<CostumeSurface> costumes(final AvatarRenderState state) {
        final var selection = serverSelection(state);
        final Appearance appearance = appearance(state.skin);
        if (selection == null || appearance == null) return List.of();
        final List<CostumeSurface> surfaces = new ArrayList<>();
        for (final var surface : selection.surfaces()) {
            final var geometry = appearance.serverPacks.getModels().entityModels().get(surface.geometry());
            final boolean nativeBody = surface.geometry().equals("geometry.humanoid.custom") || surface.geometry().equals("geometry.humanoid.customSlim");
            final Geometry skinGeometry = geometry == null && nativeBody ? geometry(appearance, true) : null;
            if (geometry == null && skinGeometry == null) {
                unresolvedCostume(appearance, "geometry", surface.geometry());
                continue;
            }
            final var model = appearance.costumeModels.computeIfAbsent(surface.geometry(), _ ->
                    geometry == null ? BedrockGeometry.playerModel(skinGeometry.model(), appearance.slim, skinGeometry.meshes()) : BedrockGeometry.playerModel(geometry, appearance.slim, Map.of()));
            final Identifier texture = costumeTexture(appearance, surface);
            if (texture == null) {
                unresolvedCostume(appearance, "texture", surface.texture());
            } else {
                surfaces.add(new CostumeSurface(model, texture, !surface.material().contains("alphablend") && !surface.material().contains("transfluent")));
            }
        }
        return List.copyOf(surfaces);
    }

    private static void unresolvedCostume(final Appearance appearance, final String kind, final String name) {
        if (appearance.unresolvedCostumes.add(kind + ':' + name)) LOGGER.warn("Unresolved server player costume {}: {}", kind, name);
    }

    private static Identifier costumeTexture(final Appearance appearance, final BedrockPlayerControllers.Surface surface) {
        return costumeTexture(appearance, surface, true);
    }

    private static Identifier costumeTexture(final Appearance appearance, final BedrockPlayerControllers.Surface surface, final boolean crop) {
        final String key = surface.texture() + ':' + (crop ? surface.uv() : "native");
        final Identifier cached = appearance.costumeTextures.get(key);
        if (cached != null) return cached;
        for (final var pack : appearance.serverPacks.getPackStackTopToBottom()) {
            final var resource = pack.content().getShortnameImage(surface.texture());
            if (resource == null) continue;
            final BufferedImage image = resource.getImage();
            if (!supportedImage(image)) return null;
            final var uv = crop ? surface.uv() : BedrockPlayerControllers.Uv.IDENTITY;
            final int x = Math.round(uv.offsetX() * image.getWidth()), y = Math.round(uv.offsetY() * image.getHeight());
            final int width = Math.round(uv.scaleX() * image.getWidth()), height = Math.round(uv.scaleY() * image.getHeight());
            if (x < 0 || y < 0 || width < 1 || height < 1 || x + width > image.getWidth() || y + height > image.getHeight()) return null;
            final Identifier id = Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "costumes/" + appearance.bodyId.getPath().replace('/', '_') + '/' + appearance.costumeTextures.size());
            register(id, image.getSubimage(x, y, width, height));
            appearance.costumeTextures.put(key, id);
            return id;
        }
        return null;
    }

    record CostumeSurface(net.minecraft.client.model.player.PlayerModel model, Identifier texture, boolean cutout) {}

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
                appearance.standardGeometry = new Geometry(model, Map.of(), List.of(),
                        BedrockModelLocators.read(definitions, name));
        }
        return appearance.standardGeometry;
    }

    private static BedrockActorAnimation.Playback actor(final Appearance appearance) {
        if (appearance != null && appearance.serverActor != null) return appearance.serverActor;
        return appearance == null ? null : appearance.animations.body();
    }

    public static BedrockActorAnimation.Visibility bodyVisibility(final UUID uuid) {
        final var gui = BedrockGuiActorContext.current();
        final var playback = gui == null ? actor(APPEARANCES.get(uuid)) : gui.playback(actor(APPEARANCES.get(uuid)));
        return playback == null ? BedrockActorAnimation.Visibility.UNSPECIFIED : playback.visibility();
    }

    private static BedrockActorAnimation.Playback firstPersonActor(final Appearance appearance) {
        return appearance == null ? null : appearance.animations.firstPerson(actor(appearance),
                ViaFabricPlusBedrock.impl().settings().alwaysUseJavaHand().isActive());
    }

    /** Samples the native actor graph once for the body and all of its attached surfaces. */
    public static Map<String, BedrockBoneAnimation.Transform> pose(
            final Avatar entity, final AvatarRenderState state, final float partialTick) {
        final Appearance appearance = APPEARANCES.get(entity.getUUID());
        final var gui = BedrockGuiActorContext.current();
        if (gui != null) return guiPose(gui, appearance, entity, state, partialTick);
        final var actor = actor(appearance);
        final List<BedrockActorAnimation.SoundCue> sounds = new ArrayList<>();
        final List<BedrockActorAnimation.ParticleCue> particles = new ArrayList<>();
        final boolean eventsEnabled = !Minecraft.getInstance().isPaused();
        final Map<String, Object> queries = new HashMap<>(actorQueries(entity, state, partialTick));
        final Geometry geometry = geometry(appearance, true);
        if (geometry != null) queries.putAll(geometry.queries());
        if (appearance != null) appearance.particleQueries = Map.copyOf(queries);
        final var emote = BedrockEmotePlayback.sample(entity.getUUID(), entity.position(), queries, eventsEnabled, sound -> {
            if (actor != null) {
                final var cue = actor.soundCue(sound);
                if (cue != null) sounds.add(cue);
            }
        }, particle -> {
            if (actor != null) {
                final var cue = actor.particleCue(particle);
                if (cue != null) particles.add(cue);
            }
        });
        if (BedrockEmotePlayback.playing(entity.getUUID()) || !emote.isEmpty()) {
            playEffects(appearance, entity, state, emote, sounds, particles);
            return emote;
        }
        if (actor == null) return Map.of();
        actor.commands(BedrockActorState.animations(entity.getUUID()));
        final Map<String, Float> variables = actorVariables(entity, state, false);
        final var pose = actor.sample(
                (System.nanoTime() - appearance.started) / 1_000_000_000F,
                new BedrockActorAnimation.Frame(queries, variables).withParentSetup(BedrockPlayerAttachables.parentSetup(
                        entity, state, new BedrockActorAnimation.Frame(queries, variables), false, null, null)),
                eventsEnabled, sounds::add, particles::add);
        playEffects(appearance, entity, state, pose, sounds, particles);
        return pose;
    }

    private static Map<String, BedrockBoneAnimation.Transform> guiPose(final BedrockGuiActorContext gui,
            final Appearance appearance, final Avatar entity, final AvatarRenderState state, final float partialTick) {
        final var actor = gui.playback(actor(appearance));
        final Map<String, Object> queries = new HashMap<>(actorQueries(entity, state, partialTick));
        queries.put("is_in_ui", true);
        final Geometry geometry = geometry(appearance, true);
        if (geometry != null) queries.putAll(geometry.queries());
        final var emote = gui.emote().sample(entity.getUUID(), queries, sound -> {
            if (actor != null) { final var cue = actor.soundCue(sound); if (cue != null) gui.sound(cue); }
        }, particle -> {
            if (actor != null) { final var cue = actor.particleCue(particle); if (cue != null) gui.particle(cue); }
        });
        if (BedrockEmotePlayback.playing(entity.getUUID()) || !emote.isEmpty()) return emote;
        if (actor == null) return Map.of();
        actor.commands(BedrockActorState.animations(entity.getUUID()));
        final var frame = new BedrockActorAnimation.Frame(queries, actorVariables(entity, state, false));
        return actor.sample(gui.seconds(), frame.withParentSetup(BedrockPlayerAttachables.parentSetup(entity, state, frame, false, null, null)),
                true, gui::sound, gui::particle);
    }

    private static Map<String, Float> actorVariables(final Avatar entity, final AvatarRenderState state,
                                                     final boolean firstPerson) {
        final Map<String, Float> variables = new HashMap<>();
        final ItemStack useItem = entity.getUseItem();
        final ItemStack carriedItem = entity.getMainHandItem();
        variables.putAll(
                new BedrockItemAnimation.Use(
                        item(useItem, entity),
                        item(carriedItem, entity),
                        remainingUseTicks(entity),
                        action(carriedItem.getUseAnimation()))
                        .variables());
        variables.put("attack_time", state.swingAnimation);
        variables.put("player_x_rotation", state.xRot);
        variables.put("player_y_rotation", BedrockGuiActorContext.current() == null ? state.yRot : BedrockGuiActorContext.current().yaw());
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
        variables.put("is_first_person", firstPerson ? 1F : 0F);
        variables.put("is_paperdoll", 0F);
        variables.put("map_face_icon", 0F);
        return variables;
    }

    /** Keeps native first-person state local to hand submission, including nested submissions and failures. */
    public static void submitFirstPerson(final float partialTick, final AvatarRenderState state,
                                         final FirstPersonHandsAndItemsRenderState items,
                                         final Runnable submission) {
        final FirstPersonFrame previous = firstPersonFrame;
        try {
            firstPersonFrame = firstPersonFrame(state, items, partialTick);
            submission.run();
        } finally {
            firstPersonFrame = previous;
        }
    }

    private static FirstPersonFrame firstPersonFrame(final AvatarRenderState state,
                                                     final FirstPersonHandsAndItemsRenderState items,
                                                     final float partialTick) {
        final var player = Minecraft.getInstance().player;
        if (player == null || BedrockFirstPersonItemRendering.usesJavaRenderer(items.mainHandItem, items.offHandItem, player.getUseItem())) return null;
        final Appearance appearance = firstPersonAppearance(state);
        if (appearance == null) return null;
        final var source = firstPersonActor(appearance);
        if (appearance.firstPersonSource != source) {
            appearance.firstPersonSource = source;
            appearance.firstPersonActor = source.fork();
        }
        final Map<String, Object> queries = new HashMap<>(actorQueries(player, state, partialTick));
        queries.put("is_first_person", true);
        queries.put("is_spectator", state.isSpectator);
        final Geometry geometry = geometry(appearance, true);
        if (geometry != null) queries.putAll(geometry.queries());
        final var frame = BedrockFirstPersonInput.bind(
                new BedrockActorAnimation.Frame(queries, actorVariables(player, state, true), Map.of("is_first_person", 1)),
                itemAnimation(player, items.mainHandItem, items.offHandItem), items.oldMainHandHeight,
                items.mainHandHeight, items.oldOffHandHeight, items.offHandHeight, partialTick);
        appearance.firstPersonActor.commands(BedrockActorState.animations(player.getUUID()));
        final var pose = appearance.firstPersonActor.sample((System.nanoTime() - appearance.started) / 1_000_000_000F,
                frame.withParentSetup(BedrockPlayerAttachables.parentSetup(player, state, frame, true, items.mainHandItem, items.offHandItem)), false, null, null);
        final var camera = Minecraft.getInstance().options.bobView().get()
                ? appearance.firstPersonCamera.sample(player.xRotO, player.getXRot(), player.yRotO, player.getYRot(),
                    partialTick, System.nanoTime() / 1_000_000_000D)
                : BedrockFirstPersonCamera.Rotation.ZERO;
        final var scale = appearance.firstPersonActor.scale();
        final var nativeState = BedrockActorState.state(player.getUUID());
        final HandSelection selection = appearance.serverControllers == null ? null : firstPersonCostumes(appearance, pose);
        final var visibility = selection == null ? appearance.firstPersonActor.visibility() : selection.visibility();
        if (geometry != null && appearance.firstPersonModels == null) {
            final List<FirstPersonSurface> surfaces = new ArrayList<>();
            surfaces.add(new FirstPersonSurface(BedrockGeometry.animatedModel(geometry.model(), geometry.meshes()), appearance.bodyId));
            for (final var surface : appearance.surfaces)
                surfaces.add(new FirstPersonSurface(BedrockGeometry.animatedModel(surface.geometry().model(), surface.geometry().meshes()), surface.texture()));
            appearance.firstPersonModels = List.copyOf(surfaces);
        }
        final List<FirstPersonSurface> draws = selection == null ? appearance.firstPersonModels : selection.surfaces();
        final boolean nativeDrawing = !state.isInvisible && visibility.specified() && draws != null && !draws.isEmpty();
        if (nativeDrawing && selection == null) for (final var surface : draws) {
            surface.model.pose(pose);
            surface.model.visibility(visibility);
        }
        final List<BedrockPlayerAttachables.Surface> attachables = nativeDrawing
                ? BedrockPlayerAttachables.firstPerson(player, state, partialTick, items.mainHandItem, items.offHandItem, frame) : List.of();
        final Set<EquipmentSlot> unsupportedSlots = new java.util.HashSet<>();
        if (nativeDrawing) for (final var surface : attachables)
            if (!draws.getFirst().model.boneMatrices().keySet().containsAll(surface.bindings().values())) unsupportedSlots.add(surface.slot());
        return new FirstPersonFrame(appearance.bodyId, visibility, camera,
                nativeDrawing ? draws : List.of(),
                attachables.stream().filter(surface -> !unsupportedSlots.contains(surface.slot())).toList(),
                nativeDrawing ? BedrockFirstPersonActor.root(BedrockFirstPersonActor.PLAYER_RENDER_HEIGHT, player.getScale() / 16F,
                        new org.joml.Vector3f(scale.x(), scale.y(), scale.z()), false,
                        BedrockFirstPersonActor.global(player.deathTime, partialTick,
                                nativeState == null ? "" : nativeState.name(), player.getBbHeight())) : null);
    }

    private static HandSelection firstPersonCostumes(final Appearance appearance,
                                                     final Map<String, BedrockBoneAnimation.Transform> pose) {
        final List<FirstPersonSurface> draws = new ArrayList<>();
        final List<List<BedrockActorAnimation.PartVisibility>> controllers = new ArrayList<>();
        try {
            final var selection = appearance.firstPersonActor.renderControllers(appearance.serverControllers);
            for (final var surface : selection.surfaces()) {
                final var rules = surface.visibility().stream().map(rule -> new BedrockActorAnimation.PartVisibility(
                        rule.compiled(), rule.visible())).toList();
                final var visibility = new BedrockActorAnimation.Visibility(true, List.of(rules));
                controllers.add(rules);
                final var geometry = appearance.serverPacks.getModels().entityModels().get(surface.geometry());
                final boolean skinModel = surface.geometry().equals("geometry.humanoid.custom") || surface.geometry().equals("geometry.humanoid.customSlim");
                final Geometry original = geometry == null && skinModel ? geometry(appearance, true) : null;
                if (geometry == null && original == null) {
                    unresolvedCostume(appearance, "geometry", surface.geometry());
                    continue;
                }
                final Identifier texture = surface.nativeBody() ? appearance.bodyId : costumeTexture(appearance, surface, false);
                if (texture == null) {
                    unresolvedCostume(appearance, "texture", surface.texture());
                    continue;
                }
                final var material = appearance.serverMaterials.alphaTest(surface.material()).orElse(null);
                if (material == null) {
                    unresolvedCostume(appearance, "material", surface.material());
                    continue;
                }
                final var uv = surface.uv();
                final var nativeMaterial = new FirstPersonMaterial(material.cull(), surface.ignoreLighting(), material.emissive(), surface.lightMultiplier(),
                        material.uvAnimation() ? new BedrockActorUvTransform(uv.offsetX(), uv.offsetY(), uv.scaleX(), uv.scaleY()) : BedrockActorUvTransform.IDENTITY);
                final var key = new FirstPersonCostumeKey(surface.controller(), surface.geometry(), texture);
                final var draw = appearance.firstPersonCostumes.computeIfAbsent(key, _ -> new FirstPersonSurface(
                        geometry == null ? BedrockGeometry.animatedModel(original.model(), original.meshes()) : BedrockGeometry.animatedModel(geometry, Map.of()), texture));
                prepareFirstPerson(draw, pose, visibility, nativeMaterial);
                draws.add(draw);
                if (surface.nativeBody()) for (final var layer : appearance.surfaces) {
                    final var layerKey = new FirstPersonCostumeKey(surface.controller(), surface.geometry(), layer.texture());
                    final var layerDraw = appearance.firstPersonCostumes.computeIfAbsent(layerKey, _ ->
                            new FirstPersonSurface(BedrockGeometry.animatedModel(layer.geometry().model(), layer.geometry().meshes()), layer.texture()));
                    prepareFirstPerson(layerDraw, pose, visibility, nativeMaterial);
                    draws.add(layerDraw);
                }
            }
        } catch (IOException | RuntimeException invalid) {
            if (!appearance.controllerError) LOGGER.warn("Could not evaluate first-person player render controllers", invalid);
            appearance.controllerError = true;
        }
        return new HandSelection(List.copyOf(draws), new BedrockActorAnimation.Visibility(true, List.copyOf(controllers)));
    }

    private static void prepareFirstPerson(final FirstPersonSurface surface, final Map<String, BedrockBoneAnimation.Transform> pose,
                                           final BedrockActorAnimation.Visibility visibility, final FirstPersonMaterial material) {
        surface.model.pose(pose);
        surface.model.visibility(visibility);
        surface.material(material);
    }

    private record FirstPersonCostumeKey(String controller, String geometry, Identifier texture) {}
    private record HandSelection(List<FirstPersonSurface> surfaces, BedrockActorAnimation.Visibility visibility) {}

    /** Submits the actor once before Java's per-hand item transforms. */
    public static void submitFirstPersonActor(final PoseStack poses, final net.minecraft.client.renderer.SubmitNodeCollector collector,
                                              final int packedLight) {
        final var frame = firstPersonFrame;
        if (frame == null || frame.surfaces.isEmpty()) return;
        poses.pushPose();
        try {
            poses.mulPose(frame.root);
            for (int index = 0; index < frame.surfaces.size(); index++) {
                final var surface = frame.surfaces.get(index);
                collector.order(index == 0 ? 0 : 1).submitModelPart(surface.model.model().root(), poses, surface.material(),
                        BedrockActorRenderTypes.lightCoords(packedLight, surface.material.ignoreLighting()),
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, null);
            }
            final var owner = frame.surfaces.getFirst().model;
            for (final var surface : frame.attachables)
                collector.order(1).submitModel(surface.model(), new BedrockPlayerAttachables.Draw(owner.deformations(),
                        owner.boneMatrices(), surface.bindings(), surface.selection(), surface.pose()), poses,
                        surface.renderType(), BedrockActorRenderTypes.lightCoords(packedLight, surface.selection().ignoreLighting()),
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);
        } finally {
            poses.popPose();
        }
    }

    public static boolean firstPersonItemSubmitted(final net.minecraft.world.InteractionHand hand) {
        if (firstPersonFrame == null || firstPersonFrame.surfaces.isEmpty()) return false;
        final EquipmentSlot slot = hand == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        return firstPersonFrame.attachables.stream().anyMatch(surface -> surface.slot() == slot);
    }

    public static boolean firstPersonActorSubmitted() {
        return firstPersonFrame != null && !firstPersonFrame.surfaces.isEmpty();
    }

    public static float firstPersonRotation(final boolean pitch, final float fallback) {
        final var frame = firstPersonFrame;
        return frame == null ? fallback : pitch ? frame.camera.pitch() : frame.camera.yaw();
    }

    /** Applies native bobbing only when the submitted player uses our native actor graph. */
    public static boolean firstPersonBobbing(final AvatarRenderState state, final PoseStack poses, final float partialTick) {
        final var player = Minecraft.getInstance().player;
        if (!(player instanceof BedrockWalkingAnimation.Provider walking)
                || firstPersonAppearance(state) == null) return false;
        final var animation = walking.bedrockWalkingAnimation();
        poses.mulPose(animation.viewBobbing.matrix(animation.sample(partialTick), partialTick));
        return true;
    }

    /** Uses the native hand camera only for the matching, loaded actor appearance. */
    public static FirstPersonProjection firstPersonProjection(final AvatarRenderState state, final FogType fog,
                                                              final float partialTick) {
        if (firstPersonAppearance(state) == null) return null;
        final var client = Minecraft.getInstance();
        final var player = client.player;
        final float fov = BedrockFirstPersonProjection.fieldOfView(client.options.fovEffectScale().get() > 0,
                fog == FogType.WATER, player.getHealth() > 0, player.deathTime, partialTick);
        return new FirstPersonProjection(BedrockFirstPersonProjection.NEAR_PLANE, fov);
    }

    public record FirstPersonProjection(float nearPlane, float fieldOfView) {}

    /** Uses native hand updates only for the matching, loaded actor appearance. */
    public static boolean hasNativeFirstPersonAppearance(final net.minecraft.client.player.LocalPlayer player) {
        if (BedrockFirstPersonItemRendering.usesJavaRenderer(player.getMainHandItem(), player.getOffhandItem(), player.getUseItem())) return false;
        final var skin = player.getSkin();
        return skin != null && skin.body() != null && firstPersonAppearance(player.getUUID(), skin.body().id()) != null;
    }

    private static Appearance firstPersonAppearance(final AvatarRenderState state) {
        final var player = Minecraft.getInstance().player;
        if (player == null || state == null || state.skin == null || state.skin.body() == null) return null;
        if (BedrockFirstPersonItemRendering.usesJavaRenderer(player.getMainHandItem(), player.getOffhandItem(), player.getUseItem())) return null;
        return firstPersonAppearance(player.getUUID(), state.skin.body().id());
    }

    private static Appearance firstPersonAppearance(final UUID uuid, final Identifier texture) {
        final Appearance appearance = APPEARANCES.get(uuid);
        return firstPersonActor(appearance) != null && texture.equals(appearance.bodyId) ? appearance : null;
    }

    static HandVisibility firstPersonHand(final Identifier texture, final boolean right, final boolean hasSleeve) {
        final var frame = firstPersonFrame;
        if (frame == null || !frame.texture.equals(texture)) return new HandVisibility(true, hasSleeve);
        return new HandVisibility(frame.visibility.visible(right ? "rightArm" : "leftArm"),
                hasSleeve && frame.visibility.visible(right ? "rightSleeve" : "leftSleeve"));
    }

    record HandVisibility(boolean arm, boolean sleeve) {}
    private static final class FirstPersonSurface {
        private final BedrockAnimatedModel model;
        private final Identifier texture;
        private final Map<Boolean, net.minecraft.client.renderer.rendertype.RenderType> materials = new HashMap<>();
        private FirstPersonMaterial material = FirstPersonMaterial.DEFAULT;

        private FirstPersonSurface(final BedrockAnimatedModel model, final Identifier texture) {
            this.model = model;
            this.texture = texture;
        }

        private void material(final FirstPersonMaterial material) {
            if (!this.material.equals(material)) this.materials.clear();
            this.material = material;
        }

        private net.minecraft.client.renderer.rendertype.RenderType material() {
            return this.materials.computeIfAbsent(BedrockActorRenderTypes.usesNetherLighting(), nether ->
                    BedrockActorRenderTypes.create(this.texture, this.material.cull(), this.material.ignoreLighting(),
                            this.material.emissive(), this.material.multiplier(), this.material.uv(), nether));
        }
    }

    private record FirstPersonMaterial(boolean cull, boolean ignoreLighting, boolean emissive,
                                       float multiplier, BedrockActorUvTransform uv) {
        private static final FirstPersonMaterial DEFAULT = new FirstPersonMaterial(false, false, false, 1F, BedrockActorUvTransform.IDENTITY);
    }

    private record FirstPersonFrame(Identifier texture, BedrockActorAnimation.Visibility visibility,
                                    BedrockFirstPersonCamera.Rotation camera, List<FirstPersonSurface> surfaces,
                                    List<BedrockPlayerAttachables.Surface> attachables, org.joml.Matrix4f root) {}

    static boolean hasBindingBones(final AvatarRenderState state, final java.util.Collection<String> bindings) {
        final Geometry geometry = geometry(appearance(state.skin), true);
        if (geometry == null) return bindings.isEmpty();
        final var names = geometry.model().getParents().stream().map(bone -> bone.getName().toLowerCase(java.util.Locale.ROOT).replace("_", ""))
                .collect(java.util.stream.Collectors.toSet());
        return bindings.stream().allMatch(name -> names.contains(name.toLowerCase(java.util.Locale.ROOT).replace("_", "")));
    }

    static Map<String, Object> geometryQueries(final AvatarRenderState state) {
        final Geometry geometry = geometry(appearance(state.skin), true);
        return geometry == null ? Map.of() : geometry.queries();
    }

    static Map<String, Object> actorQueries(final Avatar entity, final AvatarRenderState state, final float partialTick) {
        final Map<String, Object> queries = new HashMap<>();
        if (BedrockGuiActorContext.current() != null) queries.put("is_in_ui", true);
        queries.put("life_time", state.ageInTicks / 20F);
        queries.put("frame_alpha", partialTick);
        queries.put("is_alive", entity.isAlive());
        final var owner = BedrockActorState.lifetime(entity.getUUID());
        queries.put("spellcolor", (BedrockActorAnimation.Query) _ -> BedrockActorState.spellColor(entity.getUUID(), owner));
        final var nativeState = BedrockActorState.state(entity.getUUID());
        final Map<String, Object> properties = nativeState == null ? Map.of() : nativeState.properties();
        queries.put("mark_variant", nativeState == null ? 0 : nativeState.markVariant());
        queries.put("variant", nativeState == null ? 0 : nativeState.variant());
        queries.put("property", (BedrockActorAnimation.Query) args -> args.isEmpty() ? 0 : properties.getOrDefault(String.valueOf(args.getFirst()), 0));
        queries.put("has_property", (BedrockActorAnimation.Query) args -> !args.isEmpty() && properties.containsKey(String.valueOf(args.getFirst())));
        queries.put("is_on_ground", entity.onGround());
        queries.put("is_in_water", (BedrockActorAnimation.Query) _ -> entity.isInWater());
        queries.put("ground_speed", (BedrockActorAnimation.Query) _ -> BedrockParticleQueries.groundSpeed(entity.getDeltaMovement()));
        queries.put("is_sneaking", state.isCrouching);
        queries.put("is_sleeping", entity.isSleeping());
        queries.put("is_riding", state.isPassenger);
        queries.put("is_swimming", state.isVisuallySwimming);
        queries.put("is_gliding", state.isFallFlying);
        queries.put(
                "is_charging",
                BedrockActorState.isCharging(entity.getUUID()));
        queries.put("blocking", BedrockActorState.isBlocking(entity.getUUID(), entity.isBlocking()));
        queries.put("shield_blocking_bob", BedrockActorState.shieldBlockingBob(entity.getUUID(), partialTick));
        queries.put("target_x_rotation", state.xRot);
        queries.put("head_x_rotation", BedrockPlayerQueries.headPitch(state.xRot));
        queries.put("target_y_rotation", BedrockGuiActorContext.current() == null ? state.yRot : BedrockGuiActorContext.current().yaw());
        queries.put("body_y_rotation", state.bodyRot);
        queries.put("walk_distance", entity instanceof BedrockWalkingAnimation.Provider walking
                ? walking.bedrockWalkingAnimation().sample(partialTick) : 0F);
        queries.put("modified_distance_moved", state.walkAnimationPos);
        queries.put("modified_move_speed", state.walkAnimationSpeed);
        queries.put(
                "sleep_rotation",
                state.bedOrientation == null ? 0F : state.bedOrientation.toYRot());
        queries.put("cape_flap_amount", Math.clamp(state.capeFlap / 32F, 0, 1));
        final boolean mainRight = entity.getMainArm() == HumanoidArm.RIGHT;
        queries.putAll(
                itemAnimation(entity,
                        mainRight ? state.rightHandItemStack : state.leftHandItemStack,
                        mainRight ? state.leftHandItemStack : state.rightHandItemStack)
                        .queries());
        queries.putAll(BedrockItemAnimation.equipmentQueries(Map.of(
                "slot.weapon.mainhand", item(entity.getMainHandItem(), entity),
                "slot.weapon.offhand", item(entity.getOffhandItem(), entity),
                "slot.armor.head", item(entity.getItemBySlot(EquipmentSlot.HEAD), entity),
                "slot.armor.chest", item(entity.getItemBySlot(EquipmentSlot.CHEST), entity),
                "slot.armor.legs", item(entity.getItemBySlot(EquipmentSlot.LEGS), entity),
                "slot.armor.feet", item(entity.getItemBySlot(EquipmentSlot.FEET), entity),
                "slot.armor.body", item(entity.getItemBySlot(EquipmentSlot.BODY), entity))));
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
        return Map.copyOf(queries);
    }

    private static void playEffects(
            final Appearance appearance, final Avatar entity, final AvatarRenderState state,
            final Map<String, BedrockBoneAnimation.Transform> pose, final List<BedrockActorAnimation.SoundCue> sounds,
            final List<BedrockActorAnimation.ParticleCue> particles) {
        if (appearance == null) return;
        if (sounds.isEmpty() && particles.isEmpty() && appearance.soundModel == null) return;
        final Geometry geometry = geometry(appearance, true);
        if (geometry != null && appearance.soundModel == null)
            appearance.soundModel = BedrockGeometry.animatedModel(geometry.model(), geometry.meshes());
        if (appearance.soundModel != null) appearance.soundModel.pose(pose);
        for (final var sound : sounds)
            sound.play(effectPosition(appearance, geometry, entity, state.bodyRot, sound.locator()));
        final var world = entity.level();
        final var registryOwner = BedrockActorState.lifetime(entity.getUUID());
        for (final var particle : particles) {
            if (particle.attached()) {
                particle.play(net.minecraft.world.phys.Vec3.ZERO,
                        () -> Minecraft.getInstance().level != world || entity.isRemoved()
                                && (registryOwner == null || !registryOwner.equals(BedrockActorState.lifetime(entity.getUUID())))
                                ? null : particleAttachment(appearance, geometry, entity, particle.locator()));
            } else {
                final var position = effectPosition(appearance, geometry, entity, state.bodyRot, particle.locator());
                particle.play(position, null);
            }
        }
    }

    private static BedrockParticleAttachment particleAttachment(
            final Appearance appearance, final Geometry geometry, final Avatar entity, final String name) {
        final float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        final float yaw = net.minecraft.util.Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        final var position = entity.getPosition(partialTick);
        final var locator = geometry == null ? null : geometry.locators().get(name);
        final var world = locator == null || appearance.soundModel == null ? null
                : appearance.soundModel.worldLocator(locator, position, yaw);
        if (entity.isRemoved())
            return BedrockParticleAttachment.registry(new net.minecraft.world.phys.Vec3(entity.xo, entity.yo, entity.zo),
                    entity.position(), entity.yBodyRotO, entity.yBodyRot, partialTick, world);
        return new BedrockParticleAttachment(position, yaw, world, entity.getBoundingBox(), appearance.particleQueries);
    }

    private static net.minecraft.world.phys.Vec3 effectPosition(
            final Appearance appearance, final Geometry geometry, final Avatar entity, final float bodyRot,
            final String name) {
        var position = entity.position();
        final var locator = geometry == null ? null : geometry.locators().get(name);
        final var local = locator == null || appearance.soundModel == null ? null : appearance.soundModel.locator(locator);
        if (local != null) {
            // Match the world model's X/Y flip, floor origin, pixel units, and body yaw.
            local.set(-local.x, 24 - local.y, local.z).div(16)
                    .rotateY((float) Math.toRadians(180 - bodyRot));
            position = position.add(local.x, local.y, local.z);
        }
        return position;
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
        final var data = stack.get(DataComponents.CUSTOM_DATA);
        final var tag = data == null ? null : data.copyTag();
        final String bedrockIdentifier = tag == null ? null
                : tag.getString(ItemDataRewriter.BEDROCK_IDENTIFIER_TAG).orElse(null);
        final Integer useDuration = tag == null ? null
                : tag.getInt(ItemDataRewriter.BEDROCK_USE_DURATION_TAG).filter(value -> value >= 0).orElse(null);
        final var animationTag = tag == null ? new net.minecraft.nbt.CompoundTag()
                : tag.getCompoundOrEmpty(ItemDataRewriter.BEDROCK_ANIMATION_TAG);
        final var nativeTags = animationTag.getListOrEmpty("tags").stream()
                .flatMap(value -> value.asString().stream()).toList();
        final Integer swingTicks = animationTag.getInt("swing_duration_ticks").orElse(null);
        final var kinetic = animationTag.getCompound("kinetic_weapon").map(value ->
                new ItemAnimationData.KineticWeapon(value.getIntOr("delay", 0),
                        value.getIntOr("damage_duration", 0), value.getIntOr("knockback_duration", 0),
                        value.getIntOr("dismount_duration", 0))).orElse(null);
        return BedrockItemAnimation.Item.fromIdentifiers(
                bedrockIdentifier, BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(),
                stack.getUseDuration(entity), CrossbowItem.isCharged(stack),
                new ItemAnimationData(useDuration, nativeTags, swingTicks, kinetic));
    }

    private static BedrockItemAnimation itemAnimation(final Avatar entity, final ItemStack renderedMainHand,
                                                     final ItemStack renderedOffHand) {
        return new BedrockItemAnimation(item(entity.getMainHandItem(), entity), item(entity.getOffhandItem(), entity),
                item(renderedMainHand, entity), item(renderedOffHand, entity), remainingUseTicks(entity));
    }

    private static int remainingUseTicks(final Avatar entity) {
        final ItemStack active = entity.getUseItem();
        return BedrockItemAnimation.remainingTicks(item(active, entity).maxUseTicks(),
                active.getUseDuration(entity), entity.getUseItemRemainingTicks(), entity.isUsingItem());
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
            if (appearance.previewSource != actor) {
                appearance.previewSource = actor;
                appearance.previewActor = actor.fork();
            }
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
                    appearance.previewActor.sample(
                            (System.nanoTime() - appearance.started) / 1_000_000_000F,
                            new BedrockActorAnimation.Frame(previewQueries(geometry), variables));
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
        appearance.previewModel.visibility(appearance.previewActor == null ? BedrockActorAnimation.Visibility.UNSPECIFIED
                : appearance.previewActor.visibility());
        return appearance.previewModel.model();
    }

    private static Map<String, Object> previewQueries(final Geometry geometry) {
        final Map<String, Object> queries = new HashMap<>(geometry.queries());
        queries.put("is_alive", true);
        queries.put("frame_alpha", Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        return Map.copyOf(queries);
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
        BedrockActorResources.clear();
        rendererContext = context;
        rendererEpoch++;
        BedrockPlayerAttachables.clear();
    }

    public static void clear() {
        BedrockActorResources.clear();
        BedrockPlayerAttachables.clear();
        APPEARANCES.values().forEach(BedrockPlayerSkins::release);
        APPEARANCES.clear();
        PLAYER_BY_TEXTURE.clear();
        SKIN_ASSEMBLER.clear();
        skinConnection = null;
        cachedServerPacks = null;
        cachedServerResources = null;
    }

    private static void release(final Appearance appearance) {
        final var textureManager = Minecraft.getInstance().getTextureManager();
        textureManager.release(appearance.bodyId);
        if (!appearance.headId.equals(appearance.bodyId)) textureManager.release(appearance.headId);
        if (appearance.capeId != null) {
            textureManager.release(appearance.capeId);
        }
        for (final AnimatedSurface surface : appearance.surfaces) {
            textureManager.release(surface.texture());
        }
        appearance.releaseServerTextures();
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
        return classicGeometry(name, skin.geometryData());
    }

    static Geometry classicGeometry(final String name, final String geometryData) {
        if (geometryData == null || geometryData.isBlank() || "null".equalsIgnoreCase(geometryData)) {
            return null;
        }
        try {
            final JsonObject data = JsonParser.parseString(geometryData).getAsJsonObject();
            final List<BedrockGeometryModel> models = BedrockGeometryModel.fromJson(data);
            final BedrockGeometryModel model = models.stream().filter(value -> value.getIdentifier().equals(name)).findFirst()
                .orElseGet(() -> models.isEmpty() ? null : models.getFirst());
            return model == null ? null : new Geometry(model, Map.of(), List.of(), BedrockModelLocators.read(data, model.getIdentifier()),
                    BedrockGeometryQueries.of(model, BedrockModelLocators.nativeOffsets(data, model.getIdentifier())));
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
            return new Geometry(parsedBody, Map.copyOf(bodyMeshes), List.copyOf(surfaces), BedrockModelLocators.model(body),
                    BedrockGeometryQueries.of(parsedBody, BedrockModelLocators.nativeOffsets(body)));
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

    record Geometry(BedrockGeometryModel model, Map<String, JsonObject> meshes, List<Surface> surfaces,
                    Map<String, BedrockModelLocators.Locator> locators, Map<String, Object> queries) {
        Geometry(final BedrockGeometryModel model, final Map<String, JsonObject> meshes, final List<Surface> surfaces,
                 final Map<String, BedrockModelLocators.Locator> locators) {
            this(model, meshes, surfaces, locators, BedrockGeometryQueries.of(model));
        }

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
        private final PlayerSkin headSkin;
        private final Identifier headId;
        private final long started = System.nanoTime();
        private final Geometry geometry;
        private BedrockAnimatedModel soundModel;
        private Map<String, Object> particleQueries = Map.of();
        private Geometry standardGeometry;
        private BedrockPlayerAnimations animations;
        private BedrockActorAnimation.Playback firstPersonSource, firstPersonActor;
        private BedrockActorAnimation.Playback previewSource, previewActor;
        private List<FirstPersonSurface> firstPersonModels;
        private final BedrockFirstPersonCamera firstPersonCamera = new BedrockFirstPersonCamera();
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
        private ResourcePackStorage serverPacks;
        private BedrockActorMaterialDefinitions serverMaterials;
        private final Map<FirstPersonCostumeKey, FirstPersonSurface> firstPersonCostumes = new HashMap<>();
        private boolean serverGraphActive;
        private BedrockPlayerControllers serverControllers;
        private BedrockActorAnimation.Playback serverActor;
        private BedrockPlayerControllers.Selection serverSelection;
        private float selectionAge = Float.NaN;
        private NativeActorMessage.Snapshot selectionActor;
        private boolean controllerError;
        private final Map<String, net.minecraft.client.model.player.PlayerModel> costumeModels = new HashMap<>();
        private final Map<String, Identifier> costumeTextures = new HashMap<>();
        private final java.util.Set<String> unresolvedCostumes = new java.util.HashSet<>();

        private void releaseServerTextures() {
            costumeTextures.values().forEach(Minecraft.getInstance().getTextureManager()::release);
            costumeTextures.clear();
            costumeModels.clear();
            firstPersonCostumes.clear();
            unresolvedCostumes.clear();
            controllerError = false;
        }

        private Appearance(final PlayerSkin skin, final PlayerSkin headSkin, final Identifier headId, final Geometry geometry, final boolean slim,
                           final Identifier bodyId, final Identifier capeId, final List<AnimatedSurface> surfaces, final BedrockClassicOptions options) {

            this.skin = skin;
            this.headSkin = headSkin;
            this.headId = headId;
            this.geometry = geometry;
            this.slim = slim;
            this.bodyId = bodyId;
            this.capeId = capeId;
            this.options = options;
            this.surfaces = surfaces;
        }
    }

}

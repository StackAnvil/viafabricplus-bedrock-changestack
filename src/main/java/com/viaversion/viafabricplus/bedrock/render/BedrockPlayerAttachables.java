/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAttachableSelection;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockEquipmentResources;
import net.raphimc.viabedrock.protocol.rewriter.ItemDataRewriter;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockPlayerControllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.api.util.StringUtil;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.joml.Matrix4f;

/** Native equipped pack models, with independent equipment lifetimes and connection-owned resources. */
public final class BedrockPlayerAttachables {
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final Map<Avatar, BedrockEquipmentCache<Equipped>> EQUIPPED = new WeakHashMap<>();
    private static final Map<Avatar, BedrockAttachableSelection> SELECTORS = new WeakHashMap<>();
    private static final Map<String, Optional<Resource>> RESOURCES = new HashMap<>();
    private static final Map<String, Identifier> TEXTURES = new HashMap<>();
    private static final Set<String> FAILED_SELECTIONS = new HashSet<>();
    private static final Set<String> EXPLICIT_BINDINGS = new HashSet<>();
    private static final Map<MaterialKey, RenderType> RENDER_TYPES = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(final Map.Entry<MaterialKey, RenderType> eldest) { return this.size() > 256; }
    };
    private static ResourcePackStorage currentPacks;
    private static Object currentLevel;
    private static BedrockActorMaterialDefinitions materials;

    private BedrockPlayerAttachables() {
    }

    public static List<Surface> extract(final Avatar entity, final AvatarRenderState state, final float partialTick) {
        final ResourcePackStorage packs;
        try {
            packs = BedrockEquipmentResources.get(BedrockActorResources.get());
        } catch (IOException invalid) {
            ViaFabricPlusBedrock.impl().logger().warn("Could not read native equipment resources", invalid);
            return List.of();
        }
        if (packs == null || !packs.isLoadedOnJavaClient() || packs.getAttachables() == null) {
            if (currentPacks != null) clear();
            return List.of();
        }
        if (packs != currentPacks || entity.level() != currentLevel) {
            clear();
            currentPacks = packs;
            currentLevel = entity.level();
            materials = BedrockActorMaterialDefinitions.load(packs);
            explicitBindings(packs);
        }
        final var gui = BedrockGuiActorContext.current();
        final Map<Avatar, BedrockEquipmentCache<Equipped>> equipmentCache = gui == null ? EQUIPPED
                : gui.resource(packs, "attachable_equipment", WeakHashMap::new);
        final Map<Avatar, BedrockAttachableSelection> selectors = gui == null ? SELECTORS
                : gui.resource(packs, "attachable_selectors", WeakHashMap::new);
        final BedrockEquipmentCache<Equipped> equipment = equipmentCache.computeIfAbsent(entity, _ -> new BedrockEquipmentCache<>());
        final List<Surface> result = new ArrayList<>();
        final Map<String, Object> queries = new HashMap<>(BedrockPlayerSkins.actorQueries(entity, state, partialTick));
        queries.putAll(BedrockPlayerSkins.geometryQueries(state));
        queries.put("is_invisible", state.isInvisible);
        if (gui != null) queries.put("is_in_ui", true);
        queries.put("owner_identifier", "minecraft:player");
        queries.put("is_owner_identifier_any", (BedrockActorAnimation.Query) names -> names.contains("minecraft:player"));
        final var actor = BedrockActorState.state(entity.getUUID());
        final Map<String, Object> properties = actor == null ? Map.of() : actor.properties();
        for (final EquipmentSlot slot : SLOTS) {
            final ItemStack stack = entity.getItemBySlot(slot);
            ItemIdentity identity;
            try {
                identity = identify(stack, packs, selectors.computeIfAbsent(entity, _ -> new BedrockAttachableSelection()), properties,
                        new BedrockActorAnimation.Frame(queries, Map.of("is_first_person", 0F),
                                Map.of("is_first_person", 0F, "item_slot", slot.getName())));
            } catch (IOException | RuntimeException invalid) {
                if (FAILED_SELECTIONS.add(stack.getItem().toString()))
                    ViaFabricPlusBedrock.impl().logger().warn("Could not select equipped attachable for {}", stack.getItem(), invalid);
                identity = null;
            }
            final ItemIdentity selectedIdentity = identity;
            final var entry = equipment.update(slot, identity != null && identity.variant().equals("default") ? identity : null, state.ageInTicks, () -> {
                final Resource resource = RESOURCES.computeIfAbsent(selectedIdentity.identifier(), _ -> load(selectedIdentity.identifier(), packs)).orElse(null);
                return resource == null ? null : new Equipped(resource,
                        new BedrockPlayerControllers(resource.definition, packs.getRenderControllers().renderControllers()),
                        resource.animation == null ? null : resource.animation.playback());
            });
            if (entry == null) continue;
            final Equipped equipped = entry.value();
            final Map<String, Object> context = Map.of("is_first_person", 0F, "item_slot", slot.getName());
            try {
                equipped.ownerScope = BedrockPlayerSkins.parentSetup(entity.getUUID(),
                        equipped.resource.definition.getScripts().parentSetup(), context, equipped.ownerScope);
                final float elapsed = entry.elapsed(state.ageInTicks);
                final Map<String, Float> variables = Map.of("is_first_person", 0F);
                final Map<String, BedrockBoneAnimation.Transform> pose = equipped.playback == null ? Map.of()
                        : equipped.playback.sample(elapsed, new BedrockActorAnimation.Frame(queries, variables, context), false, null);
                final var selection = equipped.controllers.select(elapsed, properties, queries, variables, context);
                for (final var selected : selection.surfaces()) {
                    final var controller = packs.getRenderControllers().renderControllers().get(selected.controller());
                    if (controller == null || !controller.materialsMap().keySet().equals(Set.of("*"))) continue;
                    final var geometry = packs.getModels().entityModels().get(selected.geometry());
                    final Identifier texture = texture(selected.texture(), packs);
                    final var material = materials.alphaTest(selected.material()).orElse(null);
                    if (geometry == null || texture == null || material == null || EXPLICIT_BINDINGS.contains(selected.geometry())) continue;
                    final Model<Draw> model = equipped.resource.models.computeIfAbsent(selected.geometry(), _ -> model(geometry));
                    result.add(new Surface(slot, model, texture, selected, pose, renderType(texture, selected, material)));
                }
            } catch (IOException | RuntimeException invalid) {
                if (!equipped.failed) ViaFabricPlusBedrock.impl().logger().warn("Could not evaluate equipped attachable {}", identity.identifier(), invalid);
                equipped.failed = true;
            }
        }
        for (final Surface surface : result) {
            switch (surface.slot()) {
                case HEAD -> {
                    state.headItem.clear();
                    state.headEquipment = ItemStack.EMPTY;
                }
                case CHEST -> state.chestEquipment = ItemStack.EMPTY;
                case LEGS -> state.legsEquipment = ItemStack.EMPTY;
                case FEET -> state.feetEquipment = ItemStack.EMPTY;
                default -> throw new IllegalStateException("Unsupported equipped attachable slot: " + surface.slot());
            }
        }
        return List.copyOf(result);
    }

    private static void explicitBindings(final ResourcePackStorage packs) {
        for (final var pack : packs.getPackStackBottomToTop()) {
            for (final String path : pack.content().getFilesDeep("models/entity/", ".json")) {
                try {
                    final var document = pack.content().getJson(path);
                    if (document.has("minecraft:geometry")) {
                        for (final var value : document.getAsJsonArray("minecraft:geometry")) {
                            final var geometry = value.getAsJsonObject();
                            binding(geometry.getAsJsonObject("description").get("identifier").getAsString(), geometry);
                        }
                    } else {
                        for (final var entry : document.entrySet()) if (entry.getKey().startsWith("geometry.") && entry.getValue().isJsonObject())
                            binding(entry.getKey(), entry.getValue().getAsJsonObject());
                    }
                } catch (RuntimeException invalid) {
                    ViaFabricPlusBedrock.impl().logger().warn("Could not inspect attachable geometry bindings {}", path, invalid);
                }
            }
        }
    }

    private static void binding(final String identifier, final com.viaversion.viaversion.libs.gson.JsonObject geometry) {
        EXPLICIT_BINDINGS.remove(identifier);
        final var bones = geometry.getAsJsonArray("bones");
        if (bones != null) for (final var bone : bones) if (bone.getAsJsonObject().has("binding")) {
            EXPLICIT_BINDINGS.add(identifier);
            break;
        }
    }

    private static ItemIdentity identify(final ItemStack stack, final ResourcePackStorage packs, final BedrockAttachableSelection selector,
                                         final Map<String, Object> properties, final BedrockActorAnimation.Frame frame) throws IOException {
        if (stack == null || stack.isEmpty()) return null;
        final var nativeData = stack.get(DataComponents.CUSTOM_DATA);
        final String nativeIdentifier = nativeData == null ? null : nativeData.copyTag().getString(ItemDataRewriter.BEDROCK_IDENTIFIER_TAG).orElse(null);
        if (nativeIdentifier != null) {
            final var definition = selector.select(packs.getAttachables(), nativeIdentifier, properties, frame);
            return definition == null ? null : new ItemIdentity(definition.identifier(), "default");
        }
        final Identifier model = stack.get(DataComponents.ITEM_MODEL);
        final var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return identify(model, data == null ? List.of() : data.strings(), packs.getAttachables().attachables().keySet());
    }

    static ItemIdentity identify(final Identifier model, final List<String> variants, final Set<String> identifiers) {
        if (model == null || !model.getNamespace().equals("viabedrock") || !model.getPath().startsWith("attachables/")) return null;
        String identifier = null;
        for (final String candidate : identifiers) {
            if (!model.getPath().equals("attachables/" + StringUtil.makeIdentifierValueSafe(candidate))) continue;
            // A lossy safe-path collision is not enough evidence to choose one native item.
            if (identifier != null) return null;
            identifier = candidate;
        }
        return identifier == null ? null : new ItemIdentity(identifier, variants.isEmpty() ? "default" : variants.getFirst());
    }

    private static Optional<Resource> load(final String identifier, final ResourcePackStorage packs) {
        try {
            final var definition = packs.getAttachables().attachables().get(identifier).attachableData();
            return Optional.of(new Resource(definition, BedrockActorAnimation.serverAttachable(packs, identifier)));
        } catch (IOException | RuntimeException invalid) {
            ViaFabricPlusBedrock.impl().logger().warn("Could not load equipped attachable {}", identifier, invalid);
            return Optional.empty();
        }
    }

    private static Model<Draw> model(final org.cube.converter.model.impl.bedrock.BedrockGeometryModel geometry) {
        final BedrockAnimatedModel animated = BedrockGeometry.animatedModel(geometry, Map.of());
        return new Model<>(animated.model().root(), RenderTypes::entityCutout) {
            @Override
            public void setupAnim(final Draw draw) {
                animated.pose(draw.pose());
                animated.bind(draw.deformations());
                animated.visibility(draw.selection().visibility());
            }
        };
    }

    private static Identifier texture(final String path, final ResourcePackStorage packs) {
        final Identifier cached = TEXTURES.get(path);
        if (cached != null) return cached;
        for (final var pack : packs.getPackStackTopToBottom()) {
            final var image = pack.content().getShortnameImage(path);
            if (image == null) continue;
            final var pixels = image.getImage();
            if (pixels == null || pixels.getWidth() < 1 || pixels.getHeight() < 1 || pixels.getWidth() > 4096 || pixels.getHeight() > 4096) return null;
            final NativeImage nativeImage = new NativeImage(pixels.getWidth(), pixels.getHeight(), false);
            for (int y = 0; y < pixels.getHeight(); y++) for (int x = 0; x < pixels.getWidth(); x++) {
                final int argb = pixels.getRGB(x, y);
                nativeImage.setPixelABGR(x, y, (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF));
            }
            final Identifier id = Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "attachables/" + TEXTURES.size());
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, nativeImage));
            TEXTURES.put(path, id);
            return id;
        }
        return null;
    }

    private static RenderType renderType(final Identifier texture, final BedrockPlayerControllers.Surface selection,
                                         final BedrockActorMaterialDefinitions.AlphaTest material) {
        final MaterialKey key = new MaterialKey(texture, material, selection.ignoreLighting(), selection.lightMultiplier(),
                selection.uv(), BedrockActorRenderTypes.usesNetherLighting());
        return RENDER_TYPES.computeIfAbsent(key, value -> {
            final var uv = value.uv();
            return BedrockActorRenderTypes.create(value.texture(), value.material().cull(), value.ignoreLighting(), value.material().emissive(),
                    value.multiplier(), new BedrockActorUvTransform(uv.offsetX(), uv.offsetY(), uv.scaleX(), uv.scaleY()), value.nether());
        });
    }

    public static void clear() {
        EQUIPPED.clear();
        SELECTORS.clear();
        RESOURCES.clear();
        if (!TEXTURES.isEmpty()) TEXTURES.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        RENDER_TYPES.clear();
        EXPLICIT_BINDINGS.clear();
        FAILED_SELECTIONS.clear();
        TEXTURES.clear();
        currentPacks = null;
        currentLevel = null;
        materials = null;
    }

    public interface State {
        List<Surface> bedrockAttachables();
        void bedrockAttachables(List<Surface> surfaces);
    }

    record ItemIdentity(String identifier, String variant) {}
    public record Surface(EquipmentSlot slot, Model<Draw> model, Identifier texture, BedrockPlayerControllers.Surface selection,
                          Map<String, BedrockBoneAnimation.Transform> pose, RenderType renderType) {}
    public record Draw(Map<String, Matrix4f> deformations, BedrockPlayerControllers.Surface selection,
                       Map<String, BedrockBoneAnimation.Transform> pose) {}

    private record MaterialKey(Identifier texture, BedrockActorMaterialDefinitions.AlphaTest material,
                               boolean ignoreLighting, float multiplier, BedrockPlayerControllers.Uv uv, boolean nether) {}

    private static final class Resource {
        private final org.cube.converter.data.bedrock.BedrockAttachableData definition;
        private final BedrockActorAnimation animation;
        private final Map<String, Model<Draw>> models = new HashMap<>();
        private Resource(final org.cube.converter.data.bedrock.BedrockAttachableData definition, final BedrockActorAnimation animation) {
            this.definition = definition;
            this.animation = animation;
        }
    }

    private static final class Equipped {
        private final Resource resource;
        private final BedrockPlayerControllers controllers;
        private final BedrockActorAnimation.Playback playback;
        private Object ownerScope;
        private boolean failed;
        private Equipped(final Resource resource,
                         final BedrockPlayerControllers controllers, final BedrockActorAnimation.Playback playback) {
            this.resource = resource;
            this.controllers = controllers;
            this.playback = playback;
        }
    }
}

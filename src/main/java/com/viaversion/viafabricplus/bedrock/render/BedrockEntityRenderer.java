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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.render.CustomEntityRenderStore.RenderData;
import com.viaversion.viaversion.api.connection.UserConnection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Interaction;
import net.raphimc.viabedrock.api.model.entity.CustomEntity;
import net.raphimc.viabedrock.api.util.StringUtil;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.cube.converter.data.bedrock.controller.BedrockRenderController;

/** Renders ViaBedrock custom actors while leaving ordinary interactions invisible. */
public final class BedrockEntityRenderer extends EntityRenderer<Interaction, EntityRenderState> {

    private final Map<ModelKey, Model<EntityRenderState>> models = new HashMap<>();
    private final Map<BedrockRenderController.UvAnimation, BedrockActorUvAnimation> uvAnimations = new HashMap<>();
    private final Map<MaterialKey, RenderType> renderTypes = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(final Map.Entry<MaterialKey, RenderType> eldest) {
            // Animated lighting and UV values must not retain a render type for every frame.
            return this.size() > 256;
        }
    };
    private final Map<String, List<BedrockEntityAnimation>> selectedAnimations = new HashMap<>();
    private Map<String, BedrockEntityAnimation> animationLibrary;
    private Map<String, BedrockAnimationController> animationControllers;
    private ResourcePackStorage currentPacks;
    private BedrockActorMaterialDefinitions materialDefinitions;

    public BedrockEntityRenderer(final EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(final Interaction entity, final Frustum frustum, final double x, final double y, final double z, final float partialTicks) {
        if (CustomEntityRenderStore.get(entity.getUUID()) != null) {
            // The renderer supplies camera world coordinates, not entity-relative offsets.
            return entity.distanceToSqr(x, y, z) <= 96D * 96D;
        }
        return super.shouldRender(entity, frustum, x, y, z, partialTicks);
    }

    @Override
    public void extractRenderState(final Interaction entity, final EntityRenderState renderState, final float partialTicks) {
        super.extractRenderState(entity, renderState, partialTicks);
        if (!(renderState instanceof State state)) {
            return;
        }
        state.models = List.of();
        state.scale = 1F;
        state.animations = List.of();
        final UserConnection connection = ViaFabricPlus.api().userConnection();
        if (connection == null || !connection.has(ResourcePackStorage.class)) {
            this.currentPacks = null;
            this.materialDefinitions = null;
            this.models.clear();
            this.renderTypes.clear();
            this.uvAnimations.clear();
            this.selectedAnimations.clear();
            this.animationLibrary = null;
            this.animationControllers = null;
            return;
        }
        final RenderData renderData = CustomEntityRenderStore.get(entity.getUUID());
        if (renderData == null) {
            return;
        }
        final ResourcePackStorage packs = connection.get(ResourcePackStorage.class);
        if (this.currentPacks != packs) {
            this.currentPacks = packs;
            this.materialDefinitions = BedrockActorMaterialDefinitions.load(packs);
            this.models.clear();
            this.renderTypes.clear();
            this.uvAnimations.clear();
            this.selectedAnimations.clear();
            this.animationLibrary = null;
            this.animationControllers = null;
        }
        state.models = this.resolveModels(renderData, packs);
        state.scale = renderData.scale();
        state.animations = this.selectedAnimations.computeIfAbsent(renderData.identifier(), identifier -> {
            final var definition = packs.getEntities().get(identifier);
            if (definition == null || (definition.entityData().getScripts().animates().isEmpty()
                && definition.entityData().getAnimationControllers().isEmpty())) {
                return List.of();
            }
            if (this.animationLibrary == null) {
                this.animationLibrary = BedrockEntityAnimation.load(packs);
                this.animationControllers = BedrockAnimationController.load(packs);
            }
            return BedrockAnimationController.select(this.animationLibrary, this.animationControllers, definition.entityData());
        });
        state.yaw = entity.getYRot();
    }

    private List<RenderedModel> resolveModels(
        final RenderData renderData,
        final ResourcePackStorage packs
    ) {
        final List<RenderedModel> resolved = new ArrayList<>();
        final boolean netherLighting = BedrockActorRenderTypes.usesNetherLighting();
        for (var evaluated : renderData.models()) {
            final BedrockGeometryModel geometry = packs.getModels().entityModels().get(evaluated.geometryValue());
            if (geometry == null) {
                ViaFabricPlusBedrock.impl().logger().warn("Unresolved native entity geometry {} for {}", evaluated.geometryValue(), renderData.identifier());
                continue;
            }
            final String path = "textures/item/entities/" + StringUtil.makeIdentifierValueSafe(evaluated.textureValue().replace("textures/", "")) + ".png";
            final Identifier texture = Identifier.fromNamespaceAndPath("viabedrock", path);
            if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
                ViaFabricPlusBedrock.impl().logger().warn("Unresolved native entity texture {} for {}", evaluated.textureValue(), renderData.identifier());
                continue;
            }
            final var materials = BedrockActorMaterials.partition(geometry.getParents().stream().map(parent -> parent.getName()).toList(), evaluated.materials());
            for (var material : materials.entrySet()) {
                final ModelKey modelKey = new ModelKey(evaluated.geometryValue(), material.getValue());
                final Model<EntityRenderState> model = this.models.computeIfAbsent(modelKey, _ -> BedrockGeometry.entityModel(geometry, material.getValue()));
                final var alphaTest = this.materialDefinitions.alphaTest(material.getKey());
                final RenderType type;
                final MaterialKey key;
                final BedrockActorUvAnimation uv;
                if (alphaTest.isPresent()) {
                    key = new MaterialKey(texture, alphaTest.get().cull(), evaluated.ignoreLighting(), alphaTest.get().emissive(), evaluated.lightColorMultiplier(), netherLighting, BedrockActorUvTransform.IDENTITY);
                    type = this.renderType(key);
                    uv = alphaTest.get().uvAnimation() ? this.uvAnimations.computeIfAbsent(evaluated.uvAnimation(), BedrockActorUvAnimation::compile) : null;
                } else {
                    key = null;
                    uv = null;
                    type = RenderTypes.entityTranslucent(texture);
                }
                resolved.add(new RenderedModel(model, type, key, uv));
            }
        }
        return List.copyOf(resolved);
    }

    private RenderType renderType(final MaterialKey key) {
        return this.renderTypes.computeIfAbsent(key, _ -> BedrockActorRenderTypes.create(key.texture(), key.cull(),
            key.ignoreLighting(), key.emissive(), key.multiplier(), key.uv(), key.netherLighting()));
    }

    @Override
    public void submit(final EntityRenderState renderState, final PoseStack poseStack, final SubmitNodeCollector nodes, final CameraRenderState camera) {
        if (!(renderState instanceof State state)) {
            return;
        }
        state.animationFrame = new BedrockEntityAnimation.Frame(state.ageInTicks / 20F, state.yaw,
            camera.pos.x - state.x, camera.pos.y - state.y, camera.pos.z - state.z);
        for (RenderedModel rendered : state.models) {
            poseStack.pushPose();
            applyActorTransform(poseStack, state.yaw, state.scale);
            final RenderType type;
            if (rendered.uv != null) {
                final MaterialKey key = rendered.material;
                type = this.renderType(new MaterialKey(key.texture(), key.cull(), key.ignoreLighting(), key.emissive(),
                    key.multiplier(), key.netherLighting(), rendered.uv.evaluate(state.animationFrame)));
            } else {
                type = rendered.renderType;
            }
            nodes.submitModel(rendered.model, state, poseStack, type, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
        super.submit(renderState, poseStack, nodes, camera);
    }

    static void applyActorTransform(final PoseStack poseStack, final float yaw, final float scale) {
        // Scale around the native actor origin before compensating for the Java model origin.
        poseStack.scale(scale, scale, scale);
        poseStack.rotateDegrees(Axis.YP, 180F - yaw);
        poseStack.scale(-1F, -1F, 1F);
        poseStack.translate(0F, -1.5F, 0F);
    }

    public static final class State extends EntityRenderState {
        private List<RenderedModel> models = List.of();
        private List<BedrockEntityAnimation> animations = List.of();
        private float yaw;
        private float scale = 1F;
        private BedrockEntityAnimation.Frame animationFrame;

        BedrockEntityAnimation.Frame animationFrame() {
            return this.animationFrame;
        }

        List<BedrockEntityAnimation> animations() {
            return this.animations;
        }
    }

    private record ModelKey(String geometry, Set<String> bones) {
    }

    private record MaterialKey(Identifier texture, boolean cull, boolean ignoreLighting, boolean emissive, float multiplier, boolean netherLighting, BedrockActorUvTransform uv) {
    }

    private record RenderedModel(Model<EntityRenderState> model, RenderType renderType, MaterialKey material, BedrockActorUvAnimation uv) {
    }

}

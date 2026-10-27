/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockEquipmentOwnerTest {
    @Test
    void preparesTheSelectedPrimaryCostumeBeforeReadingEquipmentMatricesAndRestoresTheSkinFallback() {
        final var skin = model(24);
        final var costume = model(0);
        final var replacement = model(12);
        final var state = new State();
        state.pose = Map.of("head", new BedrockBoneAnimation.Transform(new BedrockBoneAnimation.Vector(32, 0, 0),
                new BedrockBoneAnimation.Vector(0, 0, 0), new BedrockBoneAnimation.Vector(1, 1, 1), false));
        skin.setupAnim(state);
        final var renderType = mock(RenderType.class);
        try (final var skins = mockStatic(BedrockPlayerSkins.class, CALLS_REAL_METHODS)) {
            skins.when(() -> BedrockPlayerSkins.costumes(state)).thenReturn(List.of(
                    new BedrockPlayerSkins.CostumeSurface(new BedrockPlayerCostumeModel(costume), renderType, false, false, BedrockActorAnimation.Visibility.UNSPECIFIED),
                    new BedrockPlayerSkins.CostumeSurface(new BedrockPlayerCostumeModel(replacement), renderType, false, false, BedrockActorAnimation.Visibility.UNSPECIFIED)));
            final var selected = BedrockPlayerSkins.equipmentOwner(state, skin);
            assertSame(costume, selected);
            final var matrices = BedrockAnimatedModel.boneMatrices(selected);
            assertEquals(24F, matrices.get("body").m31());
            assertEquals(32F, matrices.get("head").m30());
            assertEquals(32F, BedrockAnimatedModel.deformations(selected).get("head").m30());
            assertEquals(0F, BedrockAnimatedModel.boneMatrices(skin).get("body").m31());

            skins.when(() -> BedrockPlayerSkins.costumes(state)).thenReturn(List.of(
                    new BedrockPlayerSkins.CostumeSurface(new BedrockPlayerCostumeModel(replacement), renderType, false, false, BedrockActorAnimation.Visibility.UNSPECIFIED)));
            assertSame(replacement, BedrockPlayerSkins.equipmentOwner(state, skin));
            assertEquals(12F, BedrockAnimatedModel.boneMatrices(replacement).get("body").m31());
            assertEquals(32F, BedrockAnimatedModel.boneMatrices(replacement).get("head").m30());

            skins.when(() -> BedrockPlayerSkins.costumes(state)).thenReturn(List.of());
            assertSame(skin, BedrockPlayerSkins.equipmentOwner(state, skin));
            assertEquals(0F, BedrockAnimatedModel.boneMatrices(skin).get("body").m31());
        }
    }

    private static PlayerModel model(final int bodyPivot) {
        final var geometry = BedrockGeometryModel.fromJson("""
                {"minecraft:geometry":[{"description":{"identifier":"geometry.owner","texture_width":32,"texture_height":16},
                "bones":[{"name":"body","pivot":[0,%d,0]},{"name":"head","parent":"body","pivot":[0,24,0]}]}]}
                """.formatted(bodyPivot)).getFirst();
        return BedrockGeometry.playerModel(geometry, false);
    }

    private static final class State extends AvatarRenderState implements BedrockPlayerAnimationState {
        private Map<String, BedrockBoneAnimation.Transform> pose = Map.of();
        private BedrockActorAnimation.Visibility visibility = BedrockActorAnimation.Visibility.UNSPECIFIED;
        public BedrockActorAnimation.Visibility bedrockBodyVisibility() { return this.visibility; }
        public void bedrockBodyVisibility(final BedrockActorAnimation.Visibility value) { this.visibility = value; }
        public Map<String, BedrockBoneAnimation.Transform> bedrockAnimationPose() { return this.pose; }
        public void bedrockAnimationPose(final Map<String, BedrockBoneAnimation.Transform> value) { this.pose = value; }
    }
}

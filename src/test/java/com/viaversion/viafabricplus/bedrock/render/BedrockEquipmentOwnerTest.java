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

package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.pistonmaster.cubeconverter.model.impl.bedrock.BedrockGeometryModel;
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

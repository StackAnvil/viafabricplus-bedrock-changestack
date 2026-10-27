/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBonePattern;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockPlayerCostumeModelTest {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void retainsEachDeferredDrawWhenControllersShareGeometryAndAvatarState(final boolean animated) {
        final var geometry = BedrockGeometryModel.fromJson("""
                {"minecraft:geometry":[{"description":{"identifier":"geometry.draws","texture_width":64,"texture_height":64},
                "bones":[{"name":"root","pivot":[0,0,0]},
                {"name":"body","parent":"root","pivot":[0,24,0]},
                {"name":"leftArm","parent":"body","pivot":[5,22,0],"cubes":[{"origin":[4,10,-2],"size":[4,12,4],"uv":[0,0]}]},
                {"name":"rightArm","parent":"body","pivot":[-5,22,0],"cubes":[{"origin":[-8,10,-2],"size":[4,12,4],"uv":[0,0]}]}]}]}
                """).getFirst();
        final var model = new BedrockPlayerCostumeModel(BedrockGeometry.playerModel(geometry, false));
        final var state = new State();
        final var left = visibility("leftArm");
        final var right = visibility("rightArm");
        state.visibility = new BedrockActorAnimation.Visibility(true,
                List.of(left.controllers().getFirst(), right.controllers().getFirst()));
        state.pose = animated ? Map.of("body", new BedrockBoneAnimation.Transform(
                new BedrockBoneAnimation.Vector(2, 3, 0), new BedrockBoneAnimation.Vector(0, 0, 0),
                new BedrockBoneAnimation.Vector(1, 1, 1), false)) : Map.of();
        final var visibility = state.visibility;
        final var pose = state.pose;
        final var leftDraw = new BedrockPlayerCostumeModel.Draw(state, left);
        final var rightDraw = new BedrockPlayerCostumeModel.Draw(state, right);

        for (final var draw : List.of(leftDraw, rightDraw, leftDraw)) {
            model.setupAnim(draw);
            assertTrue(model.player().root().hasChild("animated"));
            assertEquals(draw == leftDraw, cube(model, "leftArm").visible);
            assertEquals(draw == rightDraw, cube(model, "rightArm").visible);
            assertEquals(animated ? 2F : 0F, model.player().body.x, 0.0001F);
            assertSame(visibility, state.visibility);
            assertSame(pose, state.pose);
        }
    }

    private static ModelPart cube(final BedrockPlayerCostumeModel model, final String bone) {
        return model.root().getChild("animated").getChild("root").getChild("body").getChild(bone).getChild("cube_0");
    }

    private static BedrockActorAnimation.Visibility visibility(final String bone) {
        return new BedrockActorAnimation.Visibility(true, List.of(List.of(
                new BedrockActorAnimation.PartVisibility(BedrockBonePattern.wildcard("*"), false),
                new BedrockActorAnimation.PartVisibility(BedrockBonePattern.wildcard(bone), true))));
    }

    private static final class State extends AvatarRenderState implements BedrockPlayerAnimationState {
        private BedrockActorAnimation.Visibility visibility;
        private Map<String, BedrockBoneAnimation.Transform> pose;
        public BedrockActorAnimation.Visibility bedrockBodyVisibility() { return this.visibility; }
        public void bedrockBodyVisibility(final BedrockActorAnimation.Visibility value) { this.visibility = value; }
        public Map<String, BedrockBoneAnimation.Transform> bedrockAnimationPose() { return this.pose; }
        public void bedrockAnimationPose(final Map<String, BedrockBoneAnimation.Transform> value) { this.pose = value; }
    }
}

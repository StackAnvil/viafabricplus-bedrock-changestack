/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.Map;
import net.raphimc.viabedrock.api.model.entity.CustomEntity;
import org.cube.converter.data.bedrock.controller.BedrockRenderController;
import org.cube.converter.parser.bedrock.controller.BedrockControllerParser;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockActorUvAnimationTest {
    @Test
    void evaluatesControllerSnapshotAgainstEachSubmittedCameraAndLifetime() {
        final var controller = BedrockControllerParser.parse("""
            {"render_controllers":{"controller.render.actor":{"uv_anim":{
              "offset":["(-query.rotation_to_camera(1) + 180) / 360 + query.life_time * 0.125",
                        "query.rotation_to_camera(0) / 180"],"scale":[-2,0.5]}}}}
            """).getFirst();
        final var snapshot = new CustomEntity.EvaluatedModel("actor", "geometry", "texture", Map.of(), false, 1F, controller.uvAnimation());
        final var animation = BedrockActorUvAnimation.compile(snapshot.uvAnimation());
        final var first = animation.evaluate(new BedrockEntityAnimation.Frame(2F, 0F, 0D, 1D, 1D));
        assertEquals(0.75F, first.offsetU());
        assertEquals(-0.25F, first.offsetV());
        final var uv = first.apply(new Matrix4f()).transform(new Vector4f(0.25F, 0.5F, 0F, 1F));
        assertEquals(0.25F, uv.x);
        assertEquals(0F, uv.y);
        final var second = animation.evaluate(new BedrockEntityAnimation.Frame(4F, 0F, 1D, 0D, 0D));
        assertEquals(1.25F, second.offsetU());
        assertEquals(0F, second.offsetV(), 0F);
    }

    @Test
    void retainsSupportedComponentsAndNativeDefaultsIndependently() {
        final var definition = new BedrockRenderController.UvAnimation("query.life_time * 0.125", "variable.unknown", "query.health", "-2");
        final var actual = BedrockActorUvAnimation.compile(definition).evaluate(new BedrockEntityAnimation.Frame(4F, 0F, 0D, 0D, 1D));
        assertEquals(new BedrockActorUvTransform(0.5F, 0F, 1F, -2F), actual);
        assertEquals(BedrockActorUvTransform.IDENTITY,
            BedrockActorUvAnimation.compile(BedrockRenderController.UvAnimation.IDENTITY)
                .evaluate(new BedrockEntityAnimation.Frame(9F, 0F, 0D, 0D, 1D)));
        final var nonfinite = new BedrockRenderController.UvAnimation("10000000000000000000000000000000000000000", "0", "10000000000000000000000000000000000000000", "query.anim_time");
        assertEquals(BedrockActorUvTransform.IDENTITY, BedrockActorUvAnimation.compile(nonfinite)
            .evaluate(new BedrockEntityAnimation.Frame(9F, 0F, 0D, 0D, 1D)));
    }
}

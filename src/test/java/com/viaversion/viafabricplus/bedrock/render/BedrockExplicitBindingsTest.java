/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAttachableBindings;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

final class BedrockExplicitBindingsTest {
    @Test
    void replacesTheAnimatedBoneAndCarriesItsOwnerThroughLocatorsAndVertices() throws Exception {
        final var model = model();
        final var root = model.model().root().getChild("root");
        final var socket = root.getChild("socket");
        final var tip = socket.getChild("tip");
        final var pose = Map.of("root", transform(false), "socket", transform(false));
        for (final float reflection : new float[]{1, -1}) {
            model.pose(pose);
            final var owner = new Matrix4f().translation(6, 22, 2).rotateY(.4F).scale(2 * reflection, 1, .5F)
                    .rotateZ(.3F);
            model.bind(Map.of(), Map.of("rightitem", owner), resolved(Map.of("socket", "rightitem")), Map.of());
            assertTrue(owner.equals(model.boneMatrices().get("socket"), .000002F));
            final var expectedTip = new Matrix4f(owner).translate(4, -7, -4)
                    .rotateZYX(radians(30), radians(20), radians(10));
            assertTrue(expectedTip.equals(model.boneMatrices().get("tip"), .000005F));
            assertTrue(owner.equals(model.locatorTransform(new BedrockModelLocators.Locator("socket", 0, 0, 0, 0, 0, 0, false)), .000002F));
            assertVertices(model, List.of(root, socket), socket, owner);
            assertVertices(model, List.of(root, socket, tip), tip, expectedTip);
            assertEquals(10F, socket.x);
            assertEquals(-13F, socket.y);
            assertEquals(4F, socket.xScale);
        }
    }

    @Test
    void bindsNestedBonesIndependentlyOfSingularParentsAndRestoresTheUnboundPose() throws Exception {
        final var model = model();
        model.pose(Map.of("root", transform(false), "socket", transform(false), "tip", transform(false)));
        final var unbound = model.boneMatrices();
        final var root = new Matrix4f().translation(1, 2, 3).scale(0);
        final var socket = new Matrix4f().translation(-6, 22, 2).rotateX(-.3F).scale(-1, 2, 3);
        final var tip = new Matrix4f().translation(1, 7, -3).rotateZ(.8F);
        final var owners = Map.of("rootanchor", root, "socketanchor", socket, "tipanchor", tip);
        for (final var order : List.of(List.of("root", "socket", "tip"), List.of("tip", "socket", "root"))) {
            final Map<String, String> bindings = new LinkedHashMap<>();
            order.forEach(name -> bindings.put(name, name + "_anchor"));
            model.bind(Map.of(), owners, resolved(bindings), Map.of());
            assertTrue(root.equals(model.boneMatrices().get("root"), .000002F));
            assertTrue(socket.equals(model.boneMatrices().get("socket"), .000002F));
            assertTrue(tip.equals(model.boneMatrices().get("tip"), .000002F));
        }
        model.bind(Map.of(), Map.of(), BedrockAttachableBindings.Resolved.EMPTY, Map.of());
        unbound.forEach((name, matrix) -> assertTrue(matrix.equals(model.boneMatrices().get(name), .000002F)));
        model.bind(Map.of("root", new Matrix4f().scale(0)), owners, resolved(Map.of("socket", "socket_anchor")), Map.of());
        assertEquals(0, model.boneMatrices().get("root").determinant());
        final var selected = new Matrix4f(socket);
        socket.identity();
        assertTrue(selected.equals(model.boneMatrices().get("socket"), .000002F));
        model.pose(Map.of());
        assertFalse(model.usesNativeMatrices());
    }

    @Test
    void clearsTheCopiedBasisForEntityRelativeRotationWithoutKeepingLocalAnimation() throws Exception {
        final var model = model();
        for (final var owner : List.of(
                new Matrix4f().translation(2, -3, 4).rotateZYX(.5F, -.2F, .7F).scale(-2, 3, .5F),
                new Matrix4f().translation(-5, 9, 3).scale(0))) {
            model.pose(Map.of("socket", transform(true)));
            model.bind(Map.of(), Map.of("rightitem", owner), resolved(Map.of("socket", "rightitem")), Map.of());
            final var expected = new Matrix4f().translation(owner.getTranslation(new Vector3f()));
            assertTrue(expected.equals(model.boneMatrices().get("socket"), .000002F));
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_NATIVE_EXPLICIT_BINDINGS", matches = ".+")
    void matchesOriginalNativeBindingSelectionAndRecursiveBoneMatrices() throws Exception {
        final var reference = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_NATIVE_EXPLICIT_BINDINGS")))).getAsJsonObject();
        assertEquals("537c0aee2e79afbdc94b44b28e00f466ae62bc50e2733d953b430db9dbaa9ee7", reference.get("sha256").getAsString());
        final var geometry = BedrockGeometryModel.fromJson(reference.get("geometry").toString()).getFirst();
        for (final var value : reference.getAsJsonArray("rows")) {
            final var row = value.getAsJsonObject();
            final var model = BedrockGeometry.animatedModel(geometry, Map.of());
            final Map<String, BedrockBoneAnimation.Transform> poses = new HashMap<>();
            row.getAsJsonObject("poses").entrySet().forEach(entry -> {
                final var pose = entry.getValue().getAsJsonObject();
                poses.put(entry.getKey(), new BedrockBoneAnimation.Transform(vector(pose.getAsJsonArray("position")),
                        vector(pose.getAsJsonArray("rotation")), vector(pose.getAsJsonArray("scale")), pose.get("relative").getAsBoolean()));
            });
            final Map<String, Matrix4f> owners = new HashMap<>();
            row.getAsJsonObject("owners").entrySet().forEach(entry -> owners.put(entry.getKey(), new Matrix4f().set(floats(entry.getValue().getAsJsonArray()))));
            final Map<String, String> bindings = new HashMap<>();
            row.getAsJsonObject("bindings").entrySet().forEach(entry -> bindings.put(entry.getKey(), entry.getValue().getAsString()));
            model.pose(poses);
            model.bind(Map.of(), owners, resolved(bindings), Map.of());
            for (final var entry : row.getAsJsonObject("matrices").entrySet()) {
                final float[] expected = floats(entry.getValue().getAsJsonArray());
                assertArrayEquals(expected, model.boneMatrices().get(entry.getKey()).get(new float[16]), .00006F, row.toString());
                final var locator = new BedrockModelLocators.Locator(entry.getKey(), 0, 0, 0, 0, 0, 0, false);
                assertArrayEquals(expected, model.locatorTransform(locator).get(new float[16]), .00006F, row.toString());
            }
        }
        assertEquals(96, reference.getAsJsonArray("rows").size());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_NATIVE_MISSING_BINDINGS", matches = ".+")
    void matchesNativeMissingAndNonStringNamesWithoutBorrowingImplicitOwnerTransforms() throws Exception {
        final var reference = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_NATIVE_MISSING_BINDINGS")))).getAsJsonObject();
        final var collision = new Matrix4f().set(floats(reference.getAsJsonObject("collisionOwner").getAsJsonArray("matrix")));
        for (final var value : reference.getAsJsonArray("rows")) {
            final var row = value.getAsJsonObject();
            final var model = BedrockGeometry.animatedModel(BedrockGeometryModel.fromJson(reference.get("geometry").toString()).getFirst(), Map.of());
            final var sameName = new Matrix4f(collision).mul(new Matrix4f(model.boneMatrices().get("socket")).invert());
            final Map<String, BedrockBoneAnimation.Transform> poses = new HashMap<>();
            row.getAsJsonObject("poses").entrySet().forEach(entry -> {
                final var pose = entry.getValue().getAsJsonObject();
                poses.put(entry.getKey(), new BedrockBoneAnimation.Transform(vector(pose.getAsJsonArray("position")),
                        vector(pose.getAsJsonArray("rotation")), vector(pose.getAsJsonArray("scale")), pose.get("relative").getAsBoolean()));
            });
            final Map<String, Matrix4f> owners = new HashMap<>();
            row.getAsJsonObject("owners").entrySet().forEach(entry -> owners.put(entry.getKey(), new Matrix4f().set(floats(entry.getValue().getAsJsonArray()))));
            owners.put("socket", collision);
            final Map<String, String> targets = new HashMap<>();
            row.getAsJsonObject("bindings").entrySet().forEach(entry -> targets.put(entry.getKey(), entry.getValue().getAsString()));
            final var declarations = java.util.Set.copyOf(targets.keySet());
            if (java.util.Set.of("number", "unknown").contains(row.get("resultType").getAsString())) targets.remove("socket");
            model.pose(poses);
            model.bind(Map.of("socket", sameName), owners, new BedrockAttachableBindings.Resolved(declarations, targets), Map.of());
            for (final var entry : row.getAsJsonObject("matrices").entrySet()) {
                final float[] expected = floats(entry.getValue().getAsJsonArray());
                assertArrayEquals(expected, model.boneMatrices().get(entry.getKey()).get(new float[16]), .00006F, row.toString());
                final var locator = new BedrockModelLocators.Locator(entry.getKey(), 0, 0, 0, 0, 0, 0, false);
                assertArrayEquals(expected, model.locatorTransform(locator).get(new float[16]), .00006F, row.toString());
            }
        }
        assertEquals(96, reference.getAsJsonArray("rows").size());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_NATIVE_BOUND_ANIMATION", matches = ".+")
    void matchesNativeChannelsAppliedToBoundBonesWithoutLosingIndependentChildren() throws Exception {
        final var reference = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_NATIVE_BOUND_ANIMATION")))).getAsJsonObject();
        final var collision = new Matrix4f().set(floats(reference.getAsJsonObject("collisionOwner").getAsJsonArray("matrix")));
        for (final var value : reference.getAsJsonArray("rows")) {
            final var row = value.getAsJsonObject();
            final var model = BedrockGeometry.animatedModel(BedrockGeometryModel.fromJson(reference.get("geometry").toString()).getFirst(), Map.of());
            final var sameName = new Matrix4f(collision).mul(new Matrix4f(model.boneMatrices().get("socket")).invert());
            final Map<String, BedrockBoneAnimation.Transform> poses = new HashMap<>();
            row.getAsJsonObject("poses").entrySet().forEach(entry -> {
                final var pose = entry.getValue().getAsJsonObject();
                poses.put(entry.getKey(), new BedrockBoneAnimation.Transform(vector(pose.getAsJsonArray("position")),
                        vector(pose.getAsJsonArray("rotation")), vector(pose.getAsJsonArray("scale")), pose.get("relative").getAsBoolean()));
            });
            final Map<String, Matrix4f> owners = new HashMap<>();
            row.getAsJsonObject("owners").entrySet().forEach(entry -> owners.put(entry.getKey(), new Matrix4f().set(floats(entry.getValue().getAsJsonArray()))));
            owners.put("socket", collision);
            final Map<String, String> targets = new HashMap<>();
            row.getAsJsonObject("bindings").entrySet().forEach(entry -> targets.put(entry.getKey(), entry.getValue().getAsString()));
            final var declarations = java.util.Set.copyOf(targets.keySet());
            if (java.util.Set.of("number", "unknown").contains(row.get("resultType").getAsString())) targets.remove("socket");
            model.pose(poses);
            model.bind(Map.of("socket", sameName), owners, new BedrockAttachableBindings.Resolved(declarations, targets), poses);
            for (final var entry : row.getAsJsonObject("matrices").entrySet()) {
                final float[] expected = floats(entry.getValue().getAsJsonArray());
                assertArrayEquals(expected, model.boneMatrices().get(entry.getKey()).get(new float[16]), .00006F, row.toString());
                final var locator = new BedrockModelLocators.Locator(entry.getKey(), 0, 0, 0, 0, 0, 0, false);
                assertArrayEquals(expected, model.locatorTransform(locator).get(new float[16]), .00006F, row.toString());
            }
        }
        assertEquals(96, reference.getAsJsonArray("rows").size());
    }

    private static BedrockAttachableBindings.Resolved resolved(final Map<String, String> targets) {
        return new BedrockAttachableBindings.Resolved(targets.keySet(), targets);
    }

    private static void assertVertices(final BedrockAnimatedModel model, final List<ModelPart> path,
                                       final ModelPart bone, final Matrix4f expectedBone) {
        final var cubePart = bone.getChild("cube_0");
        final var cube = cubePart.getRandomCube(net.minecraft.util.RandomSource.create());
        final var expected = new Matrix4f(expectedBone).m30(expectedBone.m30() / 16F)
                .m31(expectedBone.m31() / 16F).m32(expectedBone.m32() / 16F)
                .translate(cubePart.x / 16F, cubePart.y / 16F, cubePart.z / 16F)
                .rotateZYX(cubePart.zRot, cubePart.yRot, cubePart.xRot);
        final var consumer = mock(VertexConsumer.class);
        final var emitted = new ArrayList<Vector3f>();
        doAnswer(call -> {
            emitted.add(new Vector3f((float) call.getArgument(0), (float) call.getArgument(1), (float) call.getArgument(2)));
            return null;
        }).when(consumer).addVertex(anyFloat(), anyFloat(), anyFloat(), anyInt(), anyFloat(), anyFloat(), anyInt(), anyInt(), anyFloat(), anyFloat(), anyFloat());
        final var poses = new PoseStack();
        BedrockModelTransforms.visit(model.model().root(), poses, () -> {
            apply(model.model().root(), poses);
            path.forEach(part -> apply(part, poses));
            apply(cubePart, poses);
            assertTrue(expected.equals(poses.last().pose(), .000005F));
            cube.compile(poses.last(), consumer, 42, 23, -1);
        });
        int index = 0;
        for (final var polygon : cube.polygons) for (final var vertex : polygon.vertices()) {
            final var transformed = expected.transformPosition(new Vector3f(vertex.worldX(), vertex.worldY(), vertex.worldZ()));
            assertEquals(0, transformed.distance(emitted.get(index++)), .000005F);
        }
        assertEquals(24, emitted.size());
    }

    private static void apply(final ModelPart part, final PoseStack poses) {
        BedrockModelTransforms.transform(part, poses, () -> part.translateAndRotate(poses));
    }

    private static BedrockBoneAnimation.Transform transform(final boolean relative) {
        return new BedrockBoneAnimation.Transform(new BedrockBoneAnimation.Vector(7, 8, -2),
                new BedrockBoneAnimation.Vector(45, -30, 5), new BedrockBoneAnimation.Vector(4, .5F, 2), relative);
    }

    private static float radians(final float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static BedrockBoneAnimation.Vector vector(final JsonArray array) {
        return new BedrockBoneAnimation.Vector(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
    }

    private static float[] floats(final JsonArray array) {
        final float[] result = new float[array.size()];
        for (int index = 0; index < result.length; index++) result[index] = array.get(index).getAsFloat();
        return result;
    }

    private static BedrockAnimatedModel model() throws Exception {
        return BedrockGeometry.animatedModel(BedrockGeometryModel.fromJson("""
            {"minecraft:geometry":[{"description":{"identifier":"geometry.test","texture_width":64,"texture_height":64},"bones":[
             {"name":"root","pivot":[1,2,3],"rotation":[15,30,20]},
             {"name":"socket","parent":"root","pivot":[4,7,9],"rotation":[25,-10,35],
              "cubes":[{"origin":[3,5,6],"size":[2,3,4],"uv":[0,0]}]},
             {"name":"tip","parent":"socket","pivot":[8,14,5],"rotation":[10,20,30],
              "cubes":[{"origin":[7,12,2],"size":[2,3,4],"uv":[0,0]}]}]}]}
            """).getFirst(), Map.of());
    }
}

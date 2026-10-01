/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** A menu model retaining the authored hierarchy, including root and waist pivots. */
public final class BedrockAnimatedModel {
    private final Model.Simple model;
    private final Map<String, ModelPart> parts;
    private final Map<ModelPart, ModelPart> parents = new HashMap<>();

    BedrockAnimatedModel(
            final ModelPart root,
            final Map<String, ModelPart> parts,
            final BedrockGeometryModel geometry) {
        this.model = new Model.Simple(root, RenderTypes::entityTranslucent);
        final Map<String, ModelPart> normalized = new HashMap<>();
        parts.forEach((name, part) -> normalized.put(normalize(name), part));
        this.parts = Map.copyOf(normalized);
        for (final var definition : geometry.getParents()) {
            final ModelPart child = parts.get(definition.getName());
            final ModelPart parent = parts.get(definition.getParent());
            if (parent != null) this.parents.put(child, parent);
        }
    }

    public Model.Simple model() {
        return this.model;
    }

    Vector3f locator(final BedrockModelLocators.Locator locator) {
        final Matrix4f matrix = this.locatorTransform(locator);
        return matrix == null ? null : matrix.getTranslation(new Vector3f());
    }

    Matrix4f locatorTransform(final BedrockModelLocators.Locator locator) {
        final ModelPart bone = this.parts.get(normalize(locator.bone()));
        if (bone == null) return null;
        final Matrix4f matrix = new Matrix4f(this.global(bone, new HashMap<>()));
        if (locator.ignoreScale()) {
            final Vector3f scale = matrix.getScale(new Vector3f());
            if (scale.x == 0 || scale.y == 0 || scale.z == 0) return null;
            matrix.scale(1 / scale.x, 1 / scale.y, 1 / scale.z);
        }
        return matrix.translate(locator.x(), locator.y(), locator.z());
    }

    Matrix4f worldLocator(final BedrockModelLocators.Locator locator, final net.minecraft.world.phys.Vec3 position, final float yaw) {
        final Matrix4f local = this.locatorTransform(locator);
        if (local == null) return null;
        // Bone translations are pixels; particle directions retain the bone's rotation and scale.
        local.m30(local.m30() / 16F).m31(local.m31() / 16F).m32(local.m32() / 16F);
        return new Matrix4f().translation((float) position.x, (float) position.y, (float) position.z)
                .rotateY((float) Math.toRadians(180 - yaw)).translate(0, 1.5F, 0)
                .scale(-1, -1, 1).mul(local).scale(-1, -1, 1);
    }

    public void pose(final Map<String, BedrockBoneAnimation.Transform> transforms) {
        this.model.root().getAllParts().forEach(ModelPart::resetPose);
        final Map<ModelPart, Quaternionf> rotations = new HashMap<>();
        final Map<ModelPart, Quaternionf> entityRotations = new HashMap<>();
        transforms.forEach(
                (name, transform) -> {
                    final ModelPart part = this.parts.get(normalize(name));
                    if (part == null || !transform.entityRelativeRotation()) return;
                    final Vector3f rest =
                            this.rotation(part, rotations).getEulerAnglesZYX(new Vector3f());
                    entityRotations.put(
                            part,
                            new Quaternionf()
                                    .rotationZYX(
                                            rest.z
                                                    + (float)
                                                            Math.toRadians(
                                                                    transform.rotation().z()),
                                            rest.y
                                                    + (float)
                                                            Math.toRadians(
                                                                    transform.rotation().y()),
                                            rest.x
                                                    + (float)
                                                            Math.toRadians(
                                                                    transform.rotation().x())));
                });
        transforms.forEach(
                (name, transform) -> {
                    final ModelPart part = this.parts.get(normalize(name));
                    if (part == null) return;
                    part.x += transform.position().x();
                    part.y -= transform.position().y();
                    part.z += transform.position().z();
                    part.xRot += (float) Math.toRadians(transform.rotation().x());
                    part.yRot += (float) Math.toRadians(transform.rotation().y());
                    part.zRot += (float) Math.toRadians(transform.rotation().z());
                    part.xScale *= transform.scale().x();
                    part.yScale *= transform.scale().y();
                    part.zScale *= transform.scale().z();
                });
        rotations.clear();
        for (final ModelPart part : entityRotations.keySet())
            this.resolveRotation(part, entityRotations, rotations);
    }

    private Quaternionf rotation(
            final ModelPart part, final Map<ModelPart, Quaternionf> rotations) {
        final Quaternionf cached = rotations.get(part);
        if (cached != null) return cached;
        final ModelPart parent = this.parents.get(part);
        final Quaternionf value =
                parent == null
                        ? new Quaternionf()
                        : new Quaternionf(this.rotation(parent, rotations));
        value.mul(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot));
        rotations.put(part, value);
        return value;
    }

    private void resolveRotation(
            final ModelPart part,
            final Map<ModelPart, Quaternionf> absolute,
            final Map<ModelPart, Quaternionf> rotations) {
        if (rotations.containsKey(part)) return;
        final ModelPart parent = this.parents.get(part);
        if (parent != null) this.resolveRotation(parent, absolute, rotations);
        final Quaternionf desired = absolute.get(part);
        if (desired != null) {
            final Quaternionf local =
                    parent == null
                            ? new Quaternionf(desired)
                            : new Quaternionf(rotations.get(parent)).conjugate().mul(desired);
            final Vector3f euler = local.getEulerAnglesZYX(new Vector3f());
            part.setRotation(euler.x, euler.y, euler.z);
        }
        this.rotation(part, rotations);
    }

    /** Flatten global bone transforms only for armor and held-item attachment models. */
    void copyHumanoidPose(final PlayerModel target) {
        final Map<ModelPart, Matrix4f> matrices = new HashMap<>();
        final Map<String, ModelPart> humanoid =
                Map.of(
                        "head",
                        target.head,
                        "body",
                        target.body,
                        "rightarm",
                        target.rightArm,
                        "leftarm",
                        target.leftArm,
                        "rightleg",
                        target.rightLeg,
                        "leftleg",
                        target.leftLeg);
        humanoid.forEach(
                (name, destination) -> {
                    final ModelPart source = this.parts.get(name);
                    if (source == null) return;
                    source.visible = destination.visible;
                    final Matrix4f matrix = this.global(source, matrices);
                    final Vector3f position = matrix.getTranslation(new Vector3f());
                    final Vector3f rotation =
                            matrix.getUnnormalizedRotation(new Quaternionf())
                                    .normalize()
                                    .getEulerAnglesZYX(new Vector3f());
                    final Vector3f scale = matrix.getScale(new Vector3f());
                    destination.setPos(position.x, position.y, position.z);
                    destination.setRotation(rotation.x, rotation.y, rotation.z);
                    destination.xScale = scale.x;
                    destination.yScale = scale.y;
                    destination.zScale = scale.z;
                });
        target.hat.loadPose(target.head.storePose());
        target.rightSleeve.loadPose(target.rightArm.storePose());
        target.leftSleeve.loadPose(target.leftArm.storePose());
        target.rightPants.loadPose(target.rightLeg.storePose());
        target.leftPants.loadPose(target.leftLeg.storePose());
        target.jacket.loadPose(target.body.storePose());
    }

    private Matrix4f global(final ModelPart part, final Map<ModelPart, Matrix4f> matrices) {
        final Matrix4f cached = matrices.get(part);
        if (cached != null) return cached;
        final ModelPart parent = this.parents.get(part);
        final Matrix4f transform =
                parent == null ? new Matrix4f() : new Matrix4f(this.global(parent, matrices));
        transform
                .translate(part.x, part.y, part.z)
                .rotateZYX(part.zRot, part.yRot, part.xRot)
                .scale(part.xScale, part.yScale, part.zScale);
        matrices.put(part, transform);
        return transform;
    }

    private static String normalize(final String name) {
        final String normalized = name.toLowerCase(Locale.ROOT).replace("_", "");
        return normalized.equals("hip") ? "waist" : normalized;
    }
}

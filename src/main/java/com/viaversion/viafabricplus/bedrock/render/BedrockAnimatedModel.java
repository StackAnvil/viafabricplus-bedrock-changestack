/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** A menu model retaining the authored hierarchy, including root and waist pivots. */
public final class BedrockAnimatedModel {
    private final Model.Simple model;
    private final Map<String, ModelPart> parts;

    BedrockAnimatedModel(final ModelPart root, final Map<String, ModelPart> parts) {
        this.model = new Model.Simple(root, RenderTypes::entityTranslucent);
        final Map<String, ModelPart> normalized = new HashMap<>();
        parts.forEach((name, part) -> normalized.put(normalize(name), part));
        this.parts = Map.copyOf(normalized);
    }

    public Model.Simple model() {
        return this.model;
    }

    public void pose(final Map<String, BedrockBoneAnimation.Transform> transforms) {
        this.model.root().getAllParts().forEach(ModelPart::resetPose);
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
    }

    private static String normalize(final String name) {
        final String normalized = name.toLowerCase(Locale.ROOT).replace("_", "");
        return normalized.equals("hip") ? "waist" : normalized;
    }
}

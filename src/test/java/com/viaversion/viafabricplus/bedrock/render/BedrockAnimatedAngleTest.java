/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import java.util.Map;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.junit.jupiter.api.Test;

final class BedrockAnimatedAngleTest {
    @Test
    void posesAnimatedBonesWithTheNativeFloatAngles() {
        final var geometry = BedrockGeometryModel.fromJson("""
                {"minecraft:geometry":[{"description":{"identifier":"geometry.angle","texture_width":16,"texture_height":16},
                  "bones":[{"name":"root","pivot":[0,24,0]},{"name":"tip","parent":"root","pivot":[1,20,3]}]}]}
                """).getFirst();
        final var model = BedrockGeometry.animatedModel(geometry, Map.of());
        model.pose(Map.of("tip", new BedrockBoneAnimation.Transform(
                new BedrockBoneAnimation.Vector(0, 0, 0),
                new BedrockBoneAnimation.Vector(67, 67, 67),
                new BedrockBoneAnimation.Vector(1, 1, 1), false)));
        final var tip = model.model().root().getChild("root").getChild("tip");
        // Original 1.26.60.5 channel-writer/composer control, not a Java conversion result.
        assertEquals(0x3f95adef, Float.floatToRawIntBits(tip.xRot));
        assertEquals(0x3f95adef, Float.floatToRawIntBits(tip.yRot));
        assertEquals(0x3f95adef, Float.floatToRawIntBits(tip.zRot));
    }
}

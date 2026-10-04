/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

final class BedrockFirstPersonActorTest {
    @Test
    void placesConvertedPixelsInCameraSpaceWithoutJavaHandTransforms() {
        final var matrix = BedrockFirstPersonActor.root(.9F, 1F / 16F, new Vector3f(1), false);
        final var pivot = matrix.transformPosition(new Vector3f(5F / 16F, 2F / 16F, 0));
        assertEquals(5F / 16F, pivot.x);
        assertEquals(1.5078125F - .9F - 2F / 16F, pivot.y);
        assertEquals(0, pivot.z);
        final var near = matrix.transformPosition(new Vector3f(0, 0, 12F / 16F));
        assertEquals(-12F / 16F, near.z);
    }

    @Test
    void retainsSignedScriptScaleAndZeroModelScale() {
        final var collapsed = BedrockFirstPersonActor.root(.9F, 0, new Vector3f(2, -3, 4), false);
        final var point = collapsed.transformPosition(new Vector3f(9, 18, 27));
        assertEquals(0, point.x);
        assertEquals(-.9F - 3F / 128F, point.y);
        assertEquals(0, point.z);
        final var skipped = BedrockFirstPersonActor.root(.9F, .125F, new Vector3f(2, -3, 4), true);
        assertEquals(new Vector3f(4, 5.1F, -24), skipped.transformPosition(new Vector3f(1, 1, 3)));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_ACTOR_ROOT", matches = ".+")
    void matchesTargetExecutableRootMatrices() throws Exception {
        final var fixture = JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_ACTOR_ROOT")))).getAsJsonObject();
        for (final var entry : fixture.getAsJsonArray("cases")) {
            final var row = entry.getAsJsonObject();
            if (row.get("yaw").getAsFloat() != 0) continue;
            final float[] input = new float[16];
            for (int i = 0; i < 16; i++) input[i] = row.getAsJsonArray("input").get(i).getAsFloat();
            final var script = row.getAsJsonArray("script_scale");
            final var scale = row.get("uniform").isJsonNull()
                    ? new Vector3f(script.get(0).getAsFloat(), script.get(1).getAsFloat(), script.get(2).getAsFloat())
                    : new Vector3f(row.get("uniform").getAsFloat());
            final var position = row.getAsJsonArray("position");
            final var actual = new Matrix4f().set(input).translate(position.get(0).getAsFloat(), position.get(1).getAsFloat(), position.get(2).getAsFloat())
                    .mul(BedrockFirstPersonActor.root(row.get("height").getAsFloat(), row.get("model_scale").getAsFloat(), scale, row.get("skip_offset").getAsBoolean()))
                    .scale(1F / 16F).get(new float[16]);
            for (int i = 0; i < 16; i++) assertEquals(row.getAsJsonArray("result").get(i).getAsFloat(), actual[i], .00001F);
        }
    }
}

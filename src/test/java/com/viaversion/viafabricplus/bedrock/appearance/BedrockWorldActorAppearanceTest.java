/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockWorldActorAppearanceTest {
    private static BedrockWorldActorAppearance appearance(final String controller) throws Exception {
        Assumptions.assumeTrue(BedrockWorldActorAppearance.class.getResource("/assets/viafabricplus-bedrock/builtin/manifest.json") != null);
        final var files = new java.util.HashMap<String, byte[]>();
        files.put("manifest.json", ("{\"format_version\":2,\"header\":{\"name\":\"test\",\"uuid\":\""
                + java.util.UUID.randomUUID() + "\",\"version\":[1,0,0]}}").getBytes(StandardCharsets.UTF_8));
        if (controller != null) files.put("render_controllers/override.json", controller.getBytes(StandardCharsets.UTF_8));
        final var packs = BedrockEntityResources.merge(BedrockBuiltinAssets.load().library(),
                List.of(new NativeActorLibrary.Layer(true, files)), "minecraft:ender_crystal");
        return new BedrockWorldActorAppearance(packs, "minecraft:ender_crystal");
    }

    @Test
    void rendersTheBundledCrystalWithoutServerOverridesAndDoesNotFaceTheCamera() throws Exception {
        final var actor = appearance(null).playback();
        final var first = actor.sample(0, new BedrockActorAnimation.Frame(Map.of("show_bottom", true, "rotation_to_camera", 0F), Map.of("time_offset", 0F)));
        assertNotNull(first);
        assertEquals(1, first.draws().size());
        assertNotNull(first.draws().getFirst().image());
        assertFalse(first.pose().isEmpty());
        final var turned = appearance(null).playback().sample(0, new BedrockActorAnimation.Frame(Map.of("show_bottom", false, "rotation_to_camera", 180F), Map.of("time_offset", 0F)));
        assertEquals(first.pose(), turned.pose());
        assertTrue(first.draws().getFirst().surface().visibility().getFirst().visible());
        assertFalse(turned.draws().getFirst().surface().visibility().getFirst().visible());
    }

    @Test
    void keepsTheNativeCrystalRateAcrossFrameRatesAndAnimationLoops() throws Exception {
        final var definition = appearance(null);
        for (final int framesPerSecond : List.of(20, 60, 144)) {
            final var actor = definition.playback();
            BedrockWorldActorAppearance.Frame sampled = null;
            for (int frame = 0; frame <= framesPerSecond * 3; frame++) {
                final float seconds = (float) frame / framesPerSecond;
                sampled = actor.sample(seconds, new BedrockActorAnimation.Frame(
                        Map.of("show_bottom", true, "life_time", seconds), Map.of("time_offset", 0F)));
            }
            assertNotNull(sampled);
            // Target 1.26.51.1 animation.ender_crystal.move rotates each nested bone
            // by -60 degrees per second and bobs at 230 degrees per second.
            for (final String bone : List.of("outerglass", "innerglass", "crystal")) {
                assertEquals(14.5F - 3F * 60F, sampled.pose().get(bone).rotation().y(), .001F);
            }
            assertEquals(16F + (float) Math.sin(Math.toRadians(3F * 230F)) * 8F,
                    sampled.pose().get("outerglass").position().y(), .001F);
        }
    }

    @Test
    void keepsTheCrystalRandomPhaseForItsPlaybackLifetime() throws Exception {
        final var actor = appearance(null).playback();
        final var first = actor.sample(0, new BedrockActorAnimation.Frame(
                Map.of("show_bottom", true, "life_time", 0F), Map.of()));
        final var next = actor.sample(1, new BedrockActorAnimation.Frame(
                Map.of("show_bottom", true, "life_time", 1F), Map.of()));
        assertNotNull(first);
        assertNotNull(next);
        for (final String bone : List.of("outerglass", "innerglass", "crystal")) {
            assertEquals(-60F, next.pose().get(bone).rotation().y() - first.pose().get(bone).rotation().y(), .02F);
        }
    }

    @Test
    void keepsJavaFallbackWhenAnOverrideNeedsAnUnsupportedQueryOrMaterial() throws Exception {
        for (final String unsupported : List.of("query.unsupported", "Material.unsupported")) {
            final var actor = appearance("{\"render_controllers\":{\"controller.render.ender_crystal\":{\"geometry\":\"Geometry.default\",\"materials\":[{\"*\":\""
                    + unsupported + "\"}],\"textures\":[\"Texture.default\"]}}}").playback();
            assertNull(actor.sample(0, new BedrockActorAnimation.Frame(Map.of("show_bottom", true), Map.of())));
        }
    }
}

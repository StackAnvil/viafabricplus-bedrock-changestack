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
        return appearanceWithOverrides(controller == null ? Map.of() : Map.of("render_controllers/override.json", controller));
    }

    private static BedrockWorldActorAppearance appearanceWithOverrides(final Map<String, String> overrides) throws Exception {
        Assumptions.assumeTrue(BedrockWorldActorAppearance.class.getResource("/assets/viafabricplus-bedrock/builtin/manifest.json") != null);
        final var files = new java.util.HashMap<String, byte[]>();
        files.put("manifest.json", ("{\"format_version\":2,\"header\":{\"name\":\"test\",\"uuid\":\""
                + java.util.UUID.randomUUID() + "\",\"version\":[1,0,0]}}").getBytes(StandardCharsets.UTF_8));
        overrides.forEach((path, content) -> files.put(path, content.getBytes(StandardCharsets.UTF_8)));
        final var packs = BedrockEntityResources.merge(BedrockBuiltinAssets.load().library(),
                List.of(new NativeActorLibrary.Layer(true, files)), "minecraft:ender_crystal");
        return new BedrockWorldActorAppearance(packs, "minecraft:ender_crystal");
    }

    @Test
    void retainsEffectsWithTheValidatedDrawAndDoesNotRepeatConsumedOrMutedEvents() throws Exception {
        final var definition = appearanceWithOverrides(Map.of(
                "entity/ender_crystal.entity.json", """
                    {"format_version":"1.10.0","minecraft:client_entity":{"description":{
                      "identifier":"minecraft:ender_crystal","materials":{"default":"ender_crystal"},
                      "textures":{"default":"textures/entity/endercrystal/endercrystal"},
                      "geometry":{"default":"geometry.ender_crystal"},
                      "scripts":{"animate":["effects"]},"animations":{"effects":"animation.test.effects"},
                      "sound_effects":{"cue":"random.orb"},"particle_effects":{"cue":"minecraft:basic_flame_particle"},
                      "render_controllers":["controller.render.ender_crystal"]}}}
                    """,
                "animations/effects.json", """
                    {"format_version":"1.8.0","animations":{"animation.test.effects":{
                      "animation_length":1,"loop":true,
                      "sound_effects":{"0.1":{"effect":"cue","locator":"tip"}},
                      "particle_effects":{"0.2":{"effect":"cue","locator":"tip"}}}}}
                    """));
        final var input = new BedrockActorAnimation.Frame(Map.of("show_bottom", true), Map.of());
        final var actor = definition.playback();
        assertNotNull(actor.sample(0F, input, true));
        final var first = actor.sample(.25F, input, true);
        assertNotNull(first);
        assertEquals(1, first.draws().size());
        assertEquals(1, first.sounds().size());
        assertEquals(1, first.particles().size());
        final var repeated = actor.sample(.25F, input, true);
        assertTrue(repeated.sounds().isEmpty());
        assertTrue(repeated.particles().isEmpty());
        final var muted = actor.sample(1.25F, input, false);
        assertTrue(muted.sounds().isEmpty());
        assertTrue(muted.particles().isEmpty());
        final var resumed = actor.sample(2.25F, input, true);
        assertEquals(1, resumed.sounds().size());
        assertEquals(1, resumed.particles().size());
        assertThrows(UnsupportedOperationException.class, () -> first.sounds().clear());
        assertThrows(UnsupportedOperationException.class, () -> first.particles().clear());
    }

    @Test
    void rendersTheBundledCrystalWithoutServerOverridesAndDoesNotFaceTheCamera() throws Exception {
        final var actor = appearance(null).playback();
        final var first = actor.sample(0, new BedrockActorAnimation.Frame(Map.of("show_bottom", true, "rotation_to_camera", 0F), Map.of("time_offset", 0F)), false);
        assertNotNull(first);
        assertEquals(1, first.draws().size());
        assertNotNull(first.draws().getFirst().image());
        assertFalse(first.pose().isEmpty());
        final var turned = appearance(null).playback().sample(0, new BedrockActorAnimation.Frame(Map.of("show_bottom", false, "rotation_to_camera", 180F), Map.of("time_offset", 0F)), false);
        assertEquals(first.pose(), turned.pose());
        assertTrue(first.draws().getFirst().surface().visibility().getFirst().visible());
        assertFalse(turned.draws().getFirst().surface().visibility().getFirst().visible());
    }

    @Test
    void bundledUnsaddledCamelResolvesStandingAndSittingGraphs() throws Exception {
        Assumptions.assumeTrue(BedrockWorldActorAppearance.class.getResource("/assets/viafabricplus-bedrock/builtin/manifest.json") != null);
        final var packs = BedrockEntityResources.merge(BedrockBuiltinAssets.load().library(), List.of(), "minecraft:camel");
        final var definition = new BedrockWorldActorAppearance(packs, "minecraft:camel");
        final var queries = new java.util.HashMap<String, Object>();
        for (final var name : List.of("is_baby", "is_saddled", "is_sitting", "has_dash_cooldown", "is_in_water", "is_in_lava", "is_riding")) {
            queries.put(name, false);
        }
        queries.put("is_on_ground", true);
        for (final var name : List.of("modified_move_speed", "modified_distance_moved", "vertical_speed", "ground_speed", "target_x_rotation", "target_y_rotation")) {
            queries.put(name, 0F);
        }
        final var standing = definition.playback();
        assertNotNull(standing.sample(0, new BedrockActorAnimation.Frame(queries, Map.of()), false));
        final var first = standing.sample(.05F, new BedrockActorAnimation.Frame(queries, Map.of()), false);
        queries.put("is_sitting", true);
        final var sitting = definition.playback();
        assertNotNull(sitting.sample(0, new BedrockActorAnimation.Frame(queries, Map.of()), false));
        final var second = sitting.sample(.05F, new BedrockActorAnimation.Frame(queries, Map.of()), false);
        assertNotNull(first);
        assertNotNull(second);
        assertEquals(1, first.draws().size());
        assertEquals(1, second.draws().size());
        assertNotEquals(first.pose(), second.pose());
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
                        Map.of("show_bottom", true, "life_time", seconds), Map.of("time_offset", 0F)), false);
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
                Map.of("show_bottom", true, "life_time", 0F), Map.of()), false);
        final var next = actor.sample(1, new BedrockActorAnimation.Frame(
                Map.of("show_bottom", true, "life_time", 1F), Map.of()), false);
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
            assertNull(actor.sample(0, new BedrockActorAnimation.Frame(Map.of("show_bottom", true), Map.of()), false));
        }
    }
    @Test
    void bundledShulkerUsesAttachmentAndPeekVariablesForEveryFace() throws Exception {
        Assumptions.assumeTrue(BedrockWorldActorAppearance.class.getResource("/assets/viafabricplus-bedrock/builtin/manifest.json") != null);
        final var packs = BedrockEntityResources.merge(BedrockBuiltinAssets.load().library(), List.of(), "minecraft:shulker");
        final var definition = new BedrockWorldActorAppearance(packs, "minecraft:shulker");
        final var queries = Map.<String, Object>of("variant", 0, "life_time", 0F,
                "modified_distance_moved", 0F, "target_x_rotation", 0F, "target_y_rotation", 0F);
        final float[][] positions = {{0, 0, 0}, {0, 16, 0}, {0, 7.99F, 7.99F},
                {0, 7.99F, -7.99F}, {-7.99F, 7.99F, 0}, {7.99F, 7.99F, 0}};
        final float[][] rotations = {{0, 0, 0}, {180, 0, 0}, {90, 0, 180},
                {-90, 0, 0}, {0, 0, 90}, {0, 0, -90}};
        for (int face = 0; face < 6; face++) {
            final var actor = definition.playback();
            final var closed = actor.sample(0, new BedrockActorAnimation.Frame(queries,
                    Map.of("shulker.facingdirection", (float) face, "shulker.peekamount", 0F)), false);
            final var opened = actor.sample(.05F, new BedrockActorAnimation.Frame(queries,
                    Map.of("shulker.facingdirection", (float) face, "shulker.peekamount", 1F)), false);
            assertNotNull(closed);
            assertNotNull(opened);
            assertEquals(1, opened.draws().size());
            final var base = opened.pose().get("base");
            assertEquals(positions[face][0], base.position().x(), .001F);
            assertEquals(positions[face][1], base.position().y(), .001F);
            assertEquals(positions[face][2], base.position().z(), .001F);
            assertEquals(rotations[face][0], base.rotation().x(), .001F);
            assertEquals(rotations[face][1], base.rotation().y(), .001F);
            assertEquals(rotations[face][2], base.rotation().z(), .001F);
            assertNotEquals(closed.pose().get("lid"), opened.pose().get("lid"));
        }
    }

}

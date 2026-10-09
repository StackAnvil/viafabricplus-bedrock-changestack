/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class NativeUiAnimationsTest {
    @Test
    void treatsUnsetAnimationBindingsAsOmittedProperties() {
        final var explicit = track("alpha", 2, 1, 1);
        final var unset = explicit.deepCopy();
        for (final String key : List.of("duration", "from", "to", "delay", "start_delay")) {
            unset.add(key, com.google.gson.JsonNull.INSTANCE);
            explicit.remove(key);
        }
        final var animations = new NativeUiAnimations();
        final var nodes = new java.util.ArrayList<NativeUiScene.Node>();
        for (final var track : List.of(explicit, unset)) {
            final var properties = new JsonObject();
            final var tracks = new JsonArray();
            tracks.add(track);
            properties.add("animation_tracks", tracks);
            nodes.add(new NativeUiScene.Node("", "image", properties, List.of(), Integer.MIN_VALUE));
        }
        for (final long elapsed : new long[] {0, 1_000_000_000L, 3_000_000_000L})
            assertEquals(animations.opacityAt(nodes.getFirst(), elapsed), animations.opacityAt(nodes.getLast(), elapsed));
    }

    @Test
    void followsFadeHoldFadeOutUsingTheTitleClockAcrossSceneUpdates() {
        final var properties = new JsonObject();
        final var sequence = new JsonArray();
        sequence.add(track("alpha", .5F, 0, .5F));
        sequence.add(track("wait", 3.5F, 0, 0));
        sequence.add(track("alpha", 1, .5F, 0));
        properties.add("alpha_sequence", sequence);
        final var original = new NativeUiScene.Node("", "image", properties, List.of(), Integer.MIN_VALUE);
        final var replacement = new NativeUiScene.Node("", "image", properties.deepCopy(), List.of(), Integer.MIN_VALUE);
        final var animations = new NativeUiAnimations();
        final double[] seconds = {0, .25, .5, 2, 4, 4.5, 5, 6};
        final float[] expected = {0, .25F, .5F, .5F, .5F, .25F, 0, 0};
        for (int i = 0; i < seconds.length; i++) {
            final long elapsed = (long) (seconds[i] * 1_000_000_000L);
            assertEquals(expected[i], animations.opacityAt(original, elapsed).current(), .0001F);
            assertEquals(expected[i], animations.opacityAt(replacement, elapsed).current(), .0001F);
        }
    }

    @Test
    void followsNativeExponentialActionbarFadeWithExactEndpoints() {
        final var animation = new NativeUiAnimations.Track(1, 0, 3, 0, "in_expo");
        assertEquals(1, animation.value(-1));
        assertEquals(1, animation.value(0));
        assertEquals(.96875F, animation.value(1.5));
        assertEquals(.5F, animation.value(2.7), .00001F);
        assertEquals(0, animation.value(3));
        assertEquals(0, animation.value(4));
        float previous = 1;
        for (int i = 0; i <= 60; i++) {
            final float current = animation.value(i / 20D);
            org.junit.jupiter.api.Assertions.assertTrue(current <= previous);
            previous = current;
        }
    }

    private static JsonObject track(final String type, final float duration, final float from, final float to) {
        final var track = new JsonObject();
        track.addProperty("anim_type", type);
        track.addProperty("duration", duration);
        track.addProperty("from", from);
        track.addProperty("to", to);
        return track;
    }
}

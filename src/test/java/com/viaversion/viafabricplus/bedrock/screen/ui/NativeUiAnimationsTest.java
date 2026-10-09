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

    private static JsonObject track(final String type, final float duration, final float from, final float to) {
        final var track = new JsonObject();
        track.addProperty("anim_type", type);
        track.addProperty("duration", duration);
        track.addProperty("from", from);
        track.addProperty("to", to);
        return track;
    }
}

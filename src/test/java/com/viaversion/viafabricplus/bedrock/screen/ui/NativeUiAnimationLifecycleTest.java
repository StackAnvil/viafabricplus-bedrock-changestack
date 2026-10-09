/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonNull;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class NativeUiAnimationLifecycleTest {
    @Test
    void destroysTheNearestNamedAncestorWithoutRemovingSiblingFactoryInstances() {
        final String name = UUID.randomUUID().toString();
        final var text = node(UUID.randomUUID().toString(), List.of());
        final var sequence = new JsonArray();
        final var track = new JsonObject();
        track.addProperty("anim_type", "alpha");
        track.addProperty("duration", .25);
        track.add("delay", JsonNull.INSTANCE);
        track.addProperty("destroy_at_end", name);
        sequence.add(track);
        AnimationPrograms.attach(text.properties(), sequence, false);
        final var first = node("hud." + name, List.of(text));
        final var second = node(name, List.of());
        final var factory = node(UUID.randomUUID().toString(), List.of(first, second));
        factory.properties().addProperty("factory_name", UUID.randomUUID().toString());
        final var lifecycle = new NativeUiAnimationLifecycle(factory);
        lifecycle.advance(249_000_000);
        assertFalse(first.flag("ignored", false));
        lifecycle.advance(250_000_000);
        assertTrue(first.flag("ignored", false));
        assertFalse(second.flag("ignored", false));
        assertTrue(lifecycle.active());
        second.properties().addProperty("ignored", true);
        assertFalse(lifecycle.active());
    }

    @Test
    void schedulesDestructionFromActualPlayTimeAndResetRatherThanScreenAge() {
        final String name = UUID.randomUUID().toString(), play = UUID.randomUUID().toString(), reset = UUID.randomUUID().toString();
        final var root = node(name, List.of());
        final var track = new JsonObject();
        track.addProperty("anim_type", "wait");
        track.addProperty("duration", 1);
        track.addProperty("play_event", play);
        track.addProperty("reset_event", reset);
        track.addProperty("destroy_at_end", name);
        final var tracks = new JsonArray();
        tracks.add(track);
        AnimationPrograms.attach(root.properties(), tracks, false);
        final var lifecycle = new NativeUiAnimationLifecycle(root);
        lifecycle.advance(2_000_000_000L);
        assertTrue(lifecycle.active());
        lifecycle.animations().event(root, play, 2_000_000_000L);
        lifecycle.advance(2_500_000_000L);
        lifecycle.animations().event(root, reset, 2_500_000_000L);
        lifecycle.advance(4_000_000_000L);
        assertTrue(lifecycle.active());
        lifecycle.animations().event(root, play, 4_000_000_000L);
        lifecycle.advance(4_999_000_000L);
        assertTrue(lifecycle.active());
        lifecycle.advance(5_000_000_000L);
        assertFalse(lifecycle.active());
    }

    private static NativeUiScene.Node node(final String name, final List<NativeUiScene.Node> children) {
        return new NativeUiScene.Node(name, "panel", new JsonObject(), children, Integer.MIN_VALUE);
    }
}

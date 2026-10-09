/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BedrockPlayerAnimationsTest {
    private static BedrockActorAnimation animation() throws IOException {
        return BedrockActorAnimation.read(new JsonObject(), Map.of(), new JsonObject(), new JsonObject(), "1.10.0");
    }

    @Test
    void classicSkinGainsNativeHandsWhenAssetsFinishWithoutChangingItsBody() throws IOException {
        final var pending = new CompletableFuture<BedrockActorAnimation>();
        final var animations = new BedrockPlayerAnimations(pending, false);
        assertNull(animations.firstPerson(null, false));
        pending.complete(animation());
        final var hand = animations.firstPerson(null, false);
        assertNotNull(hand);
        assertSame(hand, animations.firstPerson(null, false));
        assertNull(animations.body());
        assertNotSame(hand, hand.fork());
    }

    @Test
    void bundledClassicPlayerGraphProducesVisibleFirstPersonArmsWithoutServerOverrides() {
        Assumptions.assumeTrue(BedrockPlayerAnimations.class.getResource("/assets/viafabricplus-bedrock/builtin/manifest.json") != null);
        final var loaded = BedrockClassicAssets.animations(BedrockClassicOptions.EMPTY);
        loaded.join();
        final var animations = new BedrockPlayerAnimations(loaded, false);
        final var hand = animations.firstPerson(null, false).fork();
        final var pose = hand.sample(0, new BedrockActorAnimation.Frame(
                Map.of("is_first_person", true, "get_equipped_item_name",
                        (BedrockActorAnimation.Query) arguments -> ""), Map.of("is_first_person", 1F), Map.of("is_first_person", 1)), false, null, null);
        assertNotNull(pose.get("rightarm"), pose.keySet().toString());
        assertTrue(hand.visibility().specified());
        assertTrue(hand.visibility().visible("rightArm"));
        assertFalse(hand.visibility().visible("body"));
        assertNull(animations.body());
    }

    @Test
    void javaHandOverridesCustomAndServerHandsWithoutDisablingBodyAnimations() throws IOException {
        final var animations = new BedrockPlayerAnimations(CompletableFuture.completedFuture(animation()), true);
        final var body = animations.body();
        final var server = animation().playback();
        assertNull(animations.firstPerson(body, true));
        assertNull(animations.firstPerson(server, true));
        assertSame(body, animations.body());
        assertSame(server, animations.firstPerson(server, false));
        assertSame(body, animations.firstPerson(null, false));
    }

    @Test
    void serverHandsRemainAvailableWhileBundledAssetsArePendingOrFailed() throws IOException {
        final var pending = new CompletableFuture<BedrockActorAnimation>();
        final var animations = new BedrockPlayerAnimations(pending, false);
        final var server = animation().playback();
        assertSame(server, animations.firstPerson(server, false));
        pending.completeExceptionally(new IOException());
        assertSame(server, animations.firstPerson(server, false));
        assertNull(animations.firstPerson(null, false));
        assertNull(animations.firstPerson(server, true));
    }
}

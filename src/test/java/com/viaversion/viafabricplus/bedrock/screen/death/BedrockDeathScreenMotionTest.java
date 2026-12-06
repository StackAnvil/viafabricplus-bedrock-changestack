/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.death;

import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenMotion.Stage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockDeathScreenMotionTest {
    @Test
    void overlayFadesInWhileTheBackgroundShrinks() {
        final var motion = new BedrockDeathScreenMotion();
        assertEquals(0, motion.wrapperOpacity(0));
        assertEquals(3, motion.backgroundScale(0));
        motion.enter(Stage.OVERLAY_START, 1000, true);
        assertEquals(0, motion.wrapperOpacity(1000));
        assertTrue(motion.wrapperOpacity(1400) > .5F && motion.wrapperOpacity(1400) < 1);
        assertEquals(1, motion.wrapperOpacity(1800));
        assertTrue(motion.backgroundScale(1800) > 1);
        assertEquals(1, motion.backgroundScale(6000));
        assertEquals(0, motion.messageOpacity(1800));
    }

    @Test
    void secondaryButtonWaitsAnotherFourHundredMilliseconds() {
        final var motion = new BedrockDeathScreenMotion();
        motion.enter(Stage.OVERLAY_START, 0, true);
        motion.enter(Stage.CONTENT_PROMPT, 500, true);
        assertEquals(1, motion.messageOpacity(900));
        motion.enter(Stage.CONTENT_BUTTON, 1000, true);
        assertEquals(1, motion.primaryOpacity(1400));
        assertEquals(0, motion.secondaryOpacity(1400));
        assertEquals(1, motion.secondaryOpacity(1800));
    }

    @Test
    void returningFromTheGameMenuFadesTheContentWithoutDelayOrOverlayFade() {
        final var motion = new BedrockDeathScreenMotion();
        motion.enter(Stage.OVERLAY_START, 0, true);
        motion.enter(Stage.CONTENT_BUTTON, 1000, true);
        motion.enter(Stage.BACKGROUND, 10_000, true);
        assertEquals(1, motion.wrapperOpacity(10_000));
        assertEquals(0, motion.secondaryOpacity(10_400));
        motion.enter(Stage.CONTENT_BUTTON_INSTANT, 20_000, true);
        motion.enter(Stage.CONTENT_BUTTON, 20_016, true);
        assertEquals(1, motion.wrapperOpacity(20_000));
        assertEquals(1, motion.messageOpacity(20_400));
        assertEquals(1, motion.secondaryOpacity(20_400));
    }

    @Test
    void respawnFadesTheContentOutAndThenShowsProgress() {
        final var motion = new BedrockDeathScreenMotion();
        motion.enter(Stage.OVERLAY_START, 0, true);
        motion.enter(Stage.CONTENT_BUTTON, 1000, true);
        motion.enter(Stage.CONTENT_END, 3000, true);
        assertEquals(1, motion.primaryOpacity(3000));
        assertEquals(0, motion.primaryOpacity(3400));
        assertEquals(0, motion.progressOpacity(3400));
        motion.enter(Stage.RESPAWNING, 3500, true);
        assertEquals(1, motion.progressOpacity(3900));
        assertEquals(1, motion.wrapperOpacity(3900));
    }

    @Test
    void withoutScreenAnimationsTheRouteJumpsAndTheSecondaryButtonStillWaitsForItsDelay() {
        final var motion = new BedrockDeathScreenMotion();
        motion.enter(Stage.OVERLAY_START, 0, false);
        assertEquals(1, motion.wrapperOpacity(0));
        assertEquals(1, motion.backgroundScale(0));
        motion.enter(Stage.CONTENT_PROMPT, 0, false);
        assertEquals(1, motion.messageOpacity(0));
        motion.enter(Stage.CONTENT_BUTTON, 500, false);
        assertEquals(1, motion.primaryOpacity(500));
        assertEquals(0, motion.secondaryOpacity(899));
        assertEquals(1, motion.secondaryOpacity(900));
        motion.enter(Stage.CONTENT_END, 3000, false);
        assertEquals(0, motion.primaryOpacity(3000));
    }
}

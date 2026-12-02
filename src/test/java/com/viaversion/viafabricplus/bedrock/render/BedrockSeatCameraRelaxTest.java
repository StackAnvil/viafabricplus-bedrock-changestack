/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockSeatCameraRelaxTest {

    private static final float FRAME = 1F / 60F;

    @Test
    void happyGhastSeatCameraEasesOutToItsRadiusWithoutOvershoot() {
        // The happy ghast seat: radius 8, relax smoothing 6, entered from a 4-block third-person camera.
        BedrockSeatCameraRelax.State state = new BedrockSeatCameraRelax.State(4F, 0F);
        float previous = state.distance();
        for (int frame = 0; frame < 60; frame++) {
            state = BedrockSeatCameraRelax.step(state, 8F, 6F, FRAME);
            assertTrue(state.distance() > previous && state.distance() < 8F);
            previous = state.distance();
        }
        // A critically damped spring at rate 6 has 7 * e^-6 of the gap left after one second.
        assertEquals(8F - 4F * 7F * (float) Math.exp(-6), state.distance(), 1.0E-3F);
    }

    @Test
    void aBlockedCameraMovesInAtOnceAndStopsItsRelax() {
        final BedrockSeatCameraRelax.State relaxing = new BedrockSeatCameraRelax.State(6F, 3F);
        final BedrockSeatCameraRelax.State blocked = BedrockSeatCameraRelax.step(relaxing, 2.5F, 6F, FRAME);
        assertEquals(new BedrockSeatCameraRelax.State(2.5F, 0F), blocked);
    }

    @Test
    void withoutASeatSpringTheCameraJumpsToTheFreeDistanceLikeJava() {
        final BedrockSeatCameraRelax.State state = BedrockSeatCameraRelax.step(new BedrockSeatCameraRelax.State(2F, 0F), 4F, 0F, FRAME);
        assertEquals(4F, state.distance());
    }

}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/**
 * The third-person camera distance after native camera avoidance. A blocked camera moves in at once. A camera that may move
 * out follows a damped spring, as ViaBedrock's {@code CameraAvoidance} does. The vanilla camera presets use spring 0, which
 * jumps straight to the free distance like Java. A seat's SEAT_CAMERA_RELAX_DISTANCE_SMOOTHING replaces the spring; native
 * CameraAvoidanceSystem reads it through SeatCameraRelaxDistanceSmoothingOverrideComponent.
 */
public final class BedrockSeatCameraRelax {

    private BedrockSeatCameraRelax() {
    }

    /**
     * @param previous    the last frame's distance and velocity, or null for the first frame
     * @param constrained this frame's free distance after collisions
     * @param spring      the spring rate per second
     * @param delta       the frame time in seconds
     */
    public static State step(final State previous, final float constrained, final float spring, final float delta) {
        if (previous == null || spring <= 0F || constrained < previous.distance()) {
            return new State(constrained, 0F);
        }
        final float error = previous.distance() - constrained;
        final float scaled = error * spring;
        final float sum = previous.velocity() + scaled;
        final float exponent = -spring * delta;
        final float decay = (float) Math.exp(exponent);
        return new State((delta * sum + error) * decay + constrained, ((exponent * sum + sum) - scaled) * decay);
    }

    public record State(float distance, float velocity) {
    }

}

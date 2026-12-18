/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockSprintCollisionTest {

    @Test
    void delaysSprintAutoJumpUntilTheStepReachesTheNativeTakeoffRange() {
        final AABB step = new AABB(0, 0, 3, 1, 1, 4);
        final AABB body = new AABB(.2, 0, 1.555, .8, 1.8, 2.155);
        assertFalse(BedrockSprintCollision.autoJumpProbe(body, 0, .273).intersects(step));
        assertTrue(BedrockSprintCollision.autoJumpProbe(body.move(0, 0, .277), 0, .277).intersects(step));
        assertFalse(BedrockSprintCollision.autoJumpProbe(body.move(0, 0, .277), 0, -.277).intersects(step));
    }

    @Test
    void stopsTheSprintOnceAFlatWallHoldsTheMoveInPlace() {
        // Native 1.26.60.5 capture: the first wall tick still moved 0.1749, the next move covered nothing.
        assertFalse(BedrockSprintCollision.blocksSprint(0D, 0.2806, 0D, 0.1749));
        assertTrue(BedrockSprintCollision.blocksSprint(0D, 0.1274, 0D, 0D));
    }

    @Test
    void keepsTheSprintWhileSlidingAlongAWallAtAnAngle() {
        // At yaw -30 and -45 the blocked z request is smaller than the x slide, so native keeps sprinting.
        assertFalse(BedrockSprintCollision.blocksSprint(0.1403, 0.1103, 0.1403, 0D));
        assertFalse(BedrockSprintCollision.blocksSprint(0.1984, 0.0901, 0.1984, 0D));
    }

    @Test
    void stopsWhenTheBlockedAxisDominatesTheRequest() {
        assertTrue(BedrockSprintCollision.blocksSprint(-0.2, 0.05, 0.00004, 0.05));
        assertFalse(BedrockSprintCollision.blocksSprint(-0.2, 0.05, -0.00005, 0.05));
    }

    @Test
    void keepsTheSprintForAnEqualRequestOnBothAxes() {
        assertFalse(BedrockSprintCollision.blocksSprint(0.1, -0.1, 0D, 0D));
        assertFalse(BedrockSprintCollision.blocksSprint(0D, 0D, 0D, 0D));
    }
}

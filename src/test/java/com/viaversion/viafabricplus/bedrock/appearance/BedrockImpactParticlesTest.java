/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

final class BedrockImpactParticlesTest {
    @Test
    void fragmentsStartOnTheExposedSideOfTheImpactFace() {
        final AABB wall = new AABB(16, 181, 15, 17, 182, 16);
        final var shapes = List.of(Shapes.create(wall));
        final AABB fragment = new AABB(16.4, 181.47, 14.9, 16.6, 181.67, 15.1);
        final var shift = BedrockImpactParticles.clearance(fragment, shapes);
        assertNotNull(shift);
        final AABB moved = fragment.move(shift);
        assertFalse(wall.intersects(moved));
        assertEquals(15, moved.maxZ);
        assertEquals(fragment.minY, moved.minY);
        final var opposite = BedrockImpactParticles.clearance(fragment.move(0, 0, 1), shapes);
        assertNotNull(opposite);
        assertEquals(16, fragment.move(0, 0, 1).move(opposite).minZ);
    }

    @Test
    void aCeilingHitClearsTheWholeParticleHeight() {
        final var box = new AABB(.4, 0, .4, .6, .2, .6);
        final var shift = BedrockImpactParticles.clearance(box, List.of(Shapes.block()));
        assertNotNull(shift);
        assertEquals(0, box.move(shift).maxY);
    }

    @Test
    void openAirFloorAndOffFaceOriginsStayPut() {
        final var shape = Shapes.block();
        final AABB floorHit = new AABB(.4, 1, .4, .6, 1.2, .6);
        assertNull(BedrockImpactParticles.clearance(floorHit, List.of(shape)));
        assertNull(BedrockImpactParticles.clearance(floorHit.move(0, -.05, 0), List.of(shape)));
        assertNull(BedrockImpactParticles.clearance(floorHit.move(0, 0, .5), List.of()));
    }
}

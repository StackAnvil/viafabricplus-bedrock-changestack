/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class PhysicalBoundingBoxTest {
    @Test
    void reappliesShapeOffsetsAroundCorrectedPositionWithoutMovingTheActorBack() {
        final var shape = new PhysicalBoundingBox(new AABB(7.75, .5, 2.25, 9.5, 3, 4.25), new Vec3(8, 1, 3));
        assertEquals(new AABB(-4.25, 4.5, 8.25, -2.5, 7, 10.25), shape.at(new Vec3(-4, 5, 9)));
        assertEquals(new AABB(7.75, .5, 2.25, 9.5, 3, 4.25), shape.bounds());
    }
}

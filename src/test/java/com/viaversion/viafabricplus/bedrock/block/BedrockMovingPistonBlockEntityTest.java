/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class BedrockMovingPistonBlockEntityTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void pendingEntitiesHaveSafeEmptyCollisionAndOffsetsInEveryDirection() {
        final BlockGetter level = mock(BlockGetter.class);
        for (final Direction facing : Direction.values()) {
            final var state = Blocks.MOVING_PISTON.defaultBlockState().setValue(MovingPistonBlock.FACING, facing);
            final var piston = new BedrockMovingPistonBlockEntity(BlockPos.ZERO, state);
            assertTrue(piston.getCollisionShape(level, BlockPos.ZERO).isEmpty());
            assertDoesNotThrow(() -> piston.getXOff(0.5F));
            assertDoesNotThrow(() -> piston.getYOff(0.5F));
            assertDoesNotThrow(() -> piston.getZOff(0.5F));
            assertSame(facing, piston.getDirection());
            assertTrue(piston.getMovedState().isAir());
            assertTrue(piston.awaitingData());
            assertEquals(0F, piston.getProgress(1F));
        }
    }

}

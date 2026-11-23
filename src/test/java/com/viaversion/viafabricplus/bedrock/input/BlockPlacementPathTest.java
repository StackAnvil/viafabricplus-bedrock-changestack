/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BlockPlacementPathTest {
    private static final Vec3 EYE = new Vec3(.5F, -58.37998962402344F, -3.5F);

    @Test
    void rejectsTheNewTopFaceUntilTheRayCrossesTheRetainedNextCell() {
        final var path = northPath();
        final var top = new BlockHitResult(new Vec3(.5001634359359741F, -59F, -1.7961400747299194F),
                Direction.UP, new BlockPos(0, -60, -2), false);
        assertNull(path.select(EYE, top));

        // Native re-aims onto the floor, but dispatches the retained north face of the last placed block.
        final var floor = new BlockHitResult(new Vec3(.5001088380813599F, -60F, -2.365708589553833F),
                Direction.UP, new BlockPos(0, -61, -3), false);
        final var selected = path.select(EYE, floor);
        assertNotNull(selected);
        assertEquals(new BlockPos(0, -60, -2), selected.getBlockPos());
        assertEquals(Direction.NORTH, selected.getDirection());
        assertEquals(floor.getLocation(), selected.getLocation());
        assertEquals(new BlockPos(0, -61, -3), floor.getBlockPos());
    }

    @Test
    void successfulBuildsAdvanceTheCellWhileRejectedBuildsKeepRetryingIt() {
        final var path = northPath();
        path.attempted(new BlockPos(0, -60, -3), true, false, false);
        final var hit = new BlockHitResult(new Vec3(.5000479817390442F, -59.09409713745117F, -3F),
                Direction.NORTH, new BlockPos(0, -60, -3), false);
        assertEquals(new BlockPos(0, -60, -3), path.select(EYE, hit).getBlockPos());
        path.attempted(new BlockPos(0, -60, -4), false, false, false);
        assertEquals(new BlockPos(0, -60, -3), path.select(EYE, hit).getBlockPos());
        path.clear();
        assertSame(hit, path.select(EYE, hit));
    }

    @Test
    void aRejectedFirstBuildOrNonadjacentTargetsDoNotStartAPlacementLine() {
        final var path = new BlockPlacementPath();
        final var hit = new BlockHitResult(Vec3.ZERO, Direction.UP, BlockPos.ZERO, false);
        path.attempted(BlockPos.ZERO, false, false, false);
        path.attempted(new BlockPos(1, 0, 0), false, false, false);
        assertSame(hit, path.select(EYE, hit));
        path.attempted(new BlockPos(4, 0, 0), true, false, false);
        path.attempted(new BlockPos(6, 0, 0), true, false, false);
        assertSame(hit, path.select(EYE, hit));
    }

    @Test
    void retainsTheAxisForUpwardDownwardAndHorizontalLines() {
        for (final Direction direction : Direction.values()) {
            final var path = new BlockPlacementPath();
            path.attempted(BlockPos.ZERO, true, false, false);
            path.attempted(BlockPos.ZERO.relative(direction), true, false, false);
            final BlockPos next = BlockPos.ZERO.relative(direction, 2);
            final var point = Vec3.atCenterOf(next);
            final var hit = new BlockHitResult(point, Direction.UP, next, false);
            final var selected = path.select(point, hit);
            assertNotNull(selected, direction.name());
            assertEquals(direction, selected.getDirection());
            assertEquals(BlockPos.ZERO.relative(direction), selected.getBlockPos());
        }
    }

    @Test
    void anEstablishedLineUsesTheStrictShorterDelayAfterTheSecondBuild() {
        final var path = new BlockPlacementPath();
        final var input = new ItemUseState();
        path.attempted(new BlockPos(0, -60, -1), true, false, false);
        input.attemptedBlock(1_000_000_000L, true);
        input.pace(path.active(), false, 0F, false);
        assertFalse(input.frameReady(1_300_000_000L));
        assertTrue(input.frameReady(1_300_000_001L));
        path.attempted(new BlockPos(0, -60, -2), true, false, false);
        input.attemptedBlock(1_310_000_000L, true);
        input.pace(path.active(), false, 0F, false);
        assertFalse(input.frameReady(1_510_000_000L));
        assertTrue(input.frameReady(1_510_000_001L));
    }

    @Test
    void sneakingFreezesTheLineWithoutDroppingItsBuildHistory() {
        final var path = new BlockPlacementPath();
        path.attempted(new BlockPos(0, -60, -1), true, false, false);
        path.attempted(new BlockPos(0, -60, -2), true, false, true);
        assertFalse(path.active());
        path.attempted(new BlockPos(0, -60, -3), true, false, false);
        assertTrue(path.active());
        final var hit = new BlockHitResult(new Vec3(.5000479817390442F, -59.09409713745117F, -3F),
                Direction.NORTH, new BlockPos(0, -60, -3), false);
        assertEquals(new BlockPos(0, -60, -3), path.select(EYE, hit).getBlockPos());
        path.attempted(new BlockPos(0, -60, -4), true, false, true);
        assertEquals(new BlockPos(0, -60, -3), path.select(EYE, hit).getBlockPos());
    }

    @Test
    void largeCoordinateCellsRetainNativeFloatCollapseInsteadOfGainingAnExtraExtent() {
        assertFalse(BlockPlacementPath.intersects(new BlockPos(16_777_217, 0, 0),
                new Vec3(16_777_216, 2.1F, .5F), new Vec3(16_777_218, .1F, .5F)));
    }

    @Test
    void aFailedDistantAttemptDoesNotReplaceTheLastSuccessfulBuildPosition() {
        final var path = new BlockPlacementPath();
        path.attempted(new BlockPos(0, -60, -1), true, false, false);
        path.attempted(new BlockPos(2, -60, -1), false, false, false);
        path.attempted(new BlockPos(0, -60, -2), true, false, false);
        final var top = new BlockHitResult(new Vec3(.5001634359359741F, -59F, -1.7961400747299194F),
                Direction.UP, new BlockPos(0, -60, -2), false);
        assertNull(path.select(EYE, top));
    }

    @Test
    void anAttemptOutsideTheBuildHeightKeepsItsSeparateAttemptHistoryException() {
        final var path = new BlockPlacementPath();
        path.attempted(BlockPos.ZERO, true, false, false);
        path.attempted(new BlockPos(3, 320, 0), false, true, false);
        path.attempted(new BlockPos(3, 319, 0), true, false, false);
        final Vec3 point = Vec3.atCenterOf(new BlockPos(3, 318, 0));
        final var hit = new BlockHitResult(point, Direction.UP, new BlockPos(3, 318, 0), false);
        final var selected = path.select(point, hit);
        assertEquals(Direction.DOWN, selected.getDirection());
        assertEquals(new BlockPos(3, 319, 0), selected.getBlockPos());
    }

    private static BlockPlacementPath northPath() {
        final var path = new BlockPlacementPath();
        path.attempted(new BlockPos(0, -60, -1), true, false, false);
        path.attempted(new BlockPos(0, -60, -2), true, false, false);
        return path;
    }
}

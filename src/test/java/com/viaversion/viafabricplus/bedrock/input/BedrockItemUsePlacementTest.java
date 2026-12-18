/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.MinecraftFixture;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

final class BedrockItemUsePlacementTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.SHULKER_BOX.builtInRegistryHolder().areComponentsBound()) {
            Items.SHULKER_BOX.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        }
    }

    @Test
    void forwardPlacementMatchesTheNativeSurvivalLedgeAndRejectsLongOrSteepMisses() {
        final BlockPos support = new BlockPos(0, 220, 0);
        final Vec3 eye = new Vec3(.5, 222.62, .5);
        for (final int pitch : new int[] {40, 44, 45, 47, 55, 60, 70, 75}) {
            final Vec3 end = pitch == 45 ? new Vec3(.50000035, 218.58949291, 4.53050845)
                : eye.add(Vec3.directionFromRotation(pitch, 0).scale(4.5));
            final BlockHitResult hit = BedrockItemUse.projectLedge(support, eye, end, pitch);
            if (pitch <= 44 || pitch == 75) {
                assertNull(hit);
            } else {
                assertNotNull(hit);
                assertEquals(support, hit.getBlockPos());
                assertEquals(Direction.SOUTH, hit.getDirection());
                assertEquals(1, hit.getLocation().z);
            }
        }
        assertNull(BedrockItemUse.projectLedge(support, eye, new Vec3(3, 219, 3), 46F));
        assertNull(BedrockItemUse.projectLedge(support, eye, new Vec3(.5, 221.1, 1.5), 56F));
    }

    @Test
    void twoForwardPlacementsStartAHorizontalLineThatSurvivesJumpMotion() {
        final var path = new BlockPlacementPath();
        for (int x = -1; x >= -2; x--) {
            final Vec3 eye = new Vec3(x + .5, 65.62, .5);
            final var hit = BedrockItemUse.projectLedge(new BlockPos(x, 63, 0), eye, eye.add(-2, -4, 0), 63F);
            assertNotNull(hit);
            assertEquals(Direction.WEST, hit.getDirection());
            path.attempted(hit.getBlockPos().relative(hit.getDirection()), true, false, false);
        }
        final Vec3 end = new Vec3(-4.5, 62, .5);
        final var miss = BlockHitResult.miss(end, Direction.UP, BlockPos.containing(end));
        final Vec3 airborne = new Vec3(-2.3, 66.7, .5);
        final var next = path.lineHit(airborne, miss);
        assertNotNull(next);
        final var selected = path.select(airborne, next, new Vec3(-.2, .42, 0), false);
        assertEquals(new BlockPos(-3, 63, 0), selected.getBlockPos());
        assertEquals(Direction.WEST, selected.getDirection());
        path.clear();
        assertNull(path.lineHit(airborne, miss));
    }

    @Test
    void dispenserPlacementWithoutAnyPlayerIsIgnored() {
        // The integrated server can tick a dispenser that places a shulker box before the client player exists.
        final var level = mock(Level.class);
        when(level.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        final var context = new DirectionalPlaceContext(level, new BlockPos(0, 64, 0), Direction.DOWN,
                new ItemStack(Items.SHULKER_BOX), Direction.UP);
        try (final var singleton = MinecraftFixture.use(mock(Minecraft.class))) {
            assertDoesNotThrow(() -> BedrockItemUse.placementAttempt(context, true));
            assertDoesNotThrow(() -> BedrockItemUse.placementAttempt(context, false));
        }
    }
}

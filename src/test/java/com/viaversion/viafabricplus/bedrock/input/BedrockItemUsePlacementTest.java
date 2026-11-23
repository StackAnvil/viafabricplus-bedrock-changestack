/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
    void dispenserPlacementWithoutAnyPlayerIsIgnored() {
        // The integrated server can tick a dispenser that places a shulker box before the client player exists.
        final var level = mock(Level.class);
        when(level.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        final var context = new DirectionalPlaceContext(level, new BlockPos(0, 64, 0), Direction.DOWN,
                new ItemStack(Items.SHULKER_BOX), Direction.UP);
        try (final var singleton = mockStatic(Minecraft.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(mock(Minecraft.class));
            assertDoesNotThrow(() -> BedrockItemUse.placementAttempt(context, true));
            assertDoesNotThrow(() -> BedrockItemUse.placementAttempt(context, false));
        }
    }
}

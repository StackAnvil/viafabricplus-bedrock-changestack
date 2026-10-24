/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockNativeFluidTest {
    @Test
    void preservesAllMappedLiquidLevelsAndRejectsNonliquidDictionaryStates() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (final var block : new Block[]{Blocks.WATER, Blocks.LAVA}) {
            for (final var state : block.getStateDefinition().getPossibleStates()) {
                assertSame(state.getFluidState(), BedrockNativeBlocks.decodeFluid(Block.getId(state)));
            }
        }
        assertSame(Fluids.EMPTY.defaultFluidState(), BedrockNativeBlocks.decodeFluid(-1));
        assertNull(BedrockNativeBlocks.decodeFluid(null));
        assertNull(BedrockNativeBlocks.decodeFluid(Integer.MAX_VALUE));
        assertNull(BedrockNativeBlocks.decodeFluid(Block.getId(Blocks.BEDROCK.defaultBlockState())));
        assertNull(BedrockNativeBlocks.decodeFluid(Block.getId(Blocks.OAK_SLAB.defaultBlockState())));
        assertNull(BedrockNativeBlocks.fluidState(null, 0, 0, 0));
    }
}

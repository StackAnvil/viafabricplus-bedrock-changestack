/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.block.dispatch.VariantSelector;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BedrockCarrierSelectorsTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void indexedSelectorsMatchJavasStatesInJavasOrder() {
        final StateDefinition<Block, BlockState> definition = Blocks.REDSTONE_WIRE.getStateDefinition();
        final BedrockCarrierSelectors selectors = new BedrockCarrierSelectors(definition);
        for (final String selector : List.of("", "power=7", "north=side,power=3", "power=3,north=side",
                "east=up,north=none,power=15,south=side,west=none", "north=up,,power=2")) {
            final List<BlockState> expected = definition.getPossibleStates().stream()
                    .filter(VariantSelector.predicate(definition, selector)).toList();
            final List<BlockState> actual = new ArrayList<>();
            selectors.forEachMatch(selector, actual::add);
            assertEquals(expected, actual, selector);
        }
    }

    @Test
    void invalidSelectorsFailBeforeMatchingAnyStateWithJavasMessage() {
        final StateDefinition<Block, BlockState> definition = Blocks.REDSTONE_WIRE.getStateDefinition();
        final BedrockCarrierSelectors selectors = new BedrockCarrierSelectors(definition);
        for (final String selector : List.of("power=16", "slot=1", "power", "north=side,power=99")) {
            final List<BlockState> visited = new ArrayList<>();
            final RuntimeException expected = assertThrows(RuntimeException.class, () -> VariantSelector.predicate(definition, selector));
            final RuntimeException actual = assertThrows(RuntimeException.class, () -> selectors.forEachMatch(selector, visited::add));
            assertEquals(expected.getMessage(), actual.getMessage(), selector);
            assertEquals(List.of(), visited, selector);
        }
    }
}

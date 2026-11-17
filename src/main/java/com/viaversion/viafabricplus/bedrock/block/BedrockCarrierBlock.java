/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A block whose states only carry Bedrock custom block visuals; the session supplies their shapes and light. */
public final class BedrockCarrierBlock extends Block {

    public static final int STATES = 4096;
    public static final IntegerProperty SLOT = IntegerProperty.create("slot", 0, STATES - 1);

    public BedrockCarrierBlock(final Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SLOT);
    }

}

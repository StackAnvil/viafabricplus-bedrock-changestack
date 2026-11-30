/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * A block whose states only carry Bedrock custom block visuals; the session supplies their shapes and light.
 * Each slot has a waterlogged twin for a custom block whose second Bedrock block layer holds water.
 */
public final class BedrockCarrierBlock extends Block {

    public static final int STATES = 4096;
    public static final IntegerProperty SLOT = IntegerProperty.create("slot", 0, STATES - 1);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public BedrockCarrierBlock(final Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SLOT, 0).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SLOT, WATERLOGGED);
    }

    @Override
    protected FluidState getFluidState(final BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** Returns the state id that owns a state's custom visual: a waterlogged twin shares its dry slot's visual. */
    public static int visualId(final BlockState state) {
        return Block.getId(state.getBlock() instanceof BedrockCarrierBlock && state.getValue(WATERLOGGED) ? state.setValue(WATERLOGGED, false) : state);
    }

}

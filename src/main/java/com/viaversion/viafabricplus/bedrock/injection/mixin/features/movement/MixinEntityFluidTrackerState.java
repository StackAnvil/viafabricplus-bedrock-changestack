/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import net.minecraft.core.BlockPos;
import com.viaversion.viafabricplus.bedrock.movement.replay.FluidPhysicsState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(EntityFluidInteraction.Tracker.class)
public abstract class MixinEntityFluidTrackerState implements PhysicalStateAccess.FluidTracker {
    @Shadow @Final private Holder<Fluid> fluidType;
    @Shadow private double height;
    @Shadow private boolean eyesInside;
    @Shadow private boolean wasInFluid;
    @Shadow private boolean touchedWhileMoving;
    @Shadow private BlockPos pos;
    @Shadow private EntityFluidInteraction.CurrentAccumulator currentAccumulator;
    @Shadow public abstract EntityFluidInteraction.CurrentAccumulator getOrCreateCurrentAccumulator();

    @Override
    public FluidPhysicsState.Tracker captureFluidTracker() {
        return new FluidPhysicsState.Tracker(this.fluidType, this.height, this.eyesInside, this.wasInFluid,
                this.pos, this.touchedWhileMoving, this.currentAccumulator == null ? null
                : ((PhysicalStateAccess.FluidAccumulator) this.currentAccumulator).captureFluidCurrent());
    }

    @Override
    public void restoreFluidTracker(final FluidPhysicsState.Tracker state) {
        this.wasInFluid = state.wasInFluid();
        this.pos = state.pos();
        this.touchedWhileMoving = state.touchedWhileMoving();
        if (state.accumulator() != null) {
            ((PhysicalStateAccess.FluidAccumulator) this.getOrCreateCurrentAccumulator()).restoreFluidCurrent(state.accumulator());
        }
        this.height = state.height();
        this.eyesInside = state.eyesInside();
    }
}

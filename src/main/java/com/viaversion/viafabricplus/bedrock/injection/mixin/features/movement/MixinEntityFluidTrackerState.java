/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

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

    @Override
    public FluidPhysicsState.Tracker captureFluidTracker() {
        return new FluidPhysicsState.Tracker(this.fluidType, this.height, this.eyesInside);
    }

    @Override
    public void restoreFluidTracker(final FluidPhysicsState.Tracker state) {
        this.height = state.height();
        this.eyesInside = state.eyesInside();
    }
}

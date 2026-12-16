/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.FluidCurrent;

import java.util.List;

/** Capture each current with the tracker that owns it. */
public record FluidPhysicsState(List<Tracker> trackers) {
    public FluidPhysicsState {
        trackers = List.copyOf(trackers);
    }

    public record Tracker(Holder<Fluid> type, double height, boolean eyesInside, boolean wasInFluid, BlockPos pos,
                          boolean touchedWhileMoving, Current accumulator) {}
    public record Current(double height, Vec3 current, int count, FluidCurrent.State nativeCurrent, float strength) {}
}

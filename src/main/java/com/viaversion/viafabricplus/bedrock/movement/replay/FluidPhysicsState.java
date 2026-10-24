/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.FluidCurrent;

import java.util.List;
import java.util.Map;

/** Value records own the tracker list and accumulator map instead of retaining live mutable containers. */
public record FluidPhysicsState(List<Tracker> trackers, Map<TagKey<Fluid>, Current> currents) {
    public FluidPhysicsState {
        trackers = List.copyOf(trackers);
        currents = Map.copyOf(currents);
    }

    public record Tracker(Holder<Fluid> type, double height, boolean eyesInside) {}
    public record Current(double height, Vec3 current, int count, FluidCurrent.State nativeCurrent) {}
}

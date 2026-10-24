/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Snapshot restoration keeps exact bounds. A later shape command uses the corrected actor position. */
public record PhysicalBoundingBox(AABB bounds, Vec3 position) {
    public AABB at(final Vec3 corrected) {
        return this.bounds.move(corrected.subtract(this.position));
    }
}

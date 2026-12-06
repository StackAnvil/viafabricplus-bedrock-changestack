/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import net.raphimc.viabedrock.api.model.NativeParticleRange;

/** The native option is continuous and ignores changes within its comparison tolerance. */
public final class ParticleViewDistanceSetting extends FractionSetting {

    public ParticleViewDistanceSetting() {
        super("particle_view_distance", NativeParticleRange.DEFAULT_VIEW_DISTANCE);
    }

    @Override
    public void set(final float requested) {
        this.value = NativeParticleRange.updateViewDistance(this.value, requested);
    }
}

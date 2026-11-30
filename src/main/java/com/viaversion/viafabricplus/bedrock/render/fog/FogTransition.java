/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.fog;

/** A resolved {@code transition_fog}: the initial setting in blocks and its timing. */
record FogTransition(FogSetting initial, float minPercent, float midSeconds, float midPercent, float maxSeconds) {
    /** The zeroed native default (0x152945780), which ends on the first frame. */
    static final FogTransition NONE = new FogTransition(new FogSetting(0, 0, 0, 0, 0), 0, 0, 0, 0);

    FogTransition withInitial(final FogSetting initial) {
        return new FogTransition(initial, this.minPercent, this.midSeconds, this.midPercent, this.maxSeconds);
    }

    /**
     * The share of the full setting after {@code elapsed} seconds (0x14537381a..0x145373a6c). Without a positive
     * mid point the share rises linearly to max_seconds, or stays 1 for a negative mid point. Otherwise it rises to
     * mid_percent at mid_seconds and then to 1 at max_seconds. The share never drops below min_percent.
     */
    float share(final float elapsed) {
        float share = 1F;
        if (this.midSeconds < this.maxSeconds) {
            if (this.midSeconds == 0F) {
                share = clamp(elapsed / this.maxSeconds);
            } else if (this.midSeconds > 0F) {
                final float late = elapsed >= this.midSeconds ? clamp((elapsed - this.midSeconds) / (this.maxSeconds - this.midSeconds)) : 0F;
                share = this.midPercent * (clamp(elapsed / this.midSeconds) - late) + late;
            }
        }
        return Math.max(share, this.minPercent);
    }

    private static float clamp(final float value) {
        return value > 1F ? 1F : Math.max(value, 0F);
    }
}

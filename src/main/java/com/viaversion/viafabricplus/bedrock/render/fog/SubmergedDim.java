/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.fog;

import net.minecraft.util.Mth;

/**
 * Native dims the fog color by the camera brightness while the camera is in water, lava or powder snow (flag +0x969).
 * The tick updater 0x145366450 moves the factor 10% per tick toward 0.5 + 0.5 * brightness in those media and toward 1
 * elsewhere and in the End, keeping the previous tick's value at +0x420 beside the current one at +0x41c. The fog
 * reader multiplies the target color by it (0x145373c6e..0x145373ca4) before the blend.
 */
final class SubmergedDim {
    private float current = 1F;
    private float previous = 1F;

    void reset() {
        this.current = 1F;
        this.previous = 1F;
    }

    /**
     * @param medium whether the camera is in water, lava or powder snow
     * @param end whether the camera is in the End
     * @param brightness the dimension brightness ramp at the camera's light level, after sky darkening
     */
    void tick(final boolean medium, final boolean end, final float brightness) {
        this.previous = this.current;
        final float target = medium && !end ? 0.5F + 0.5F * brightness : 1F;
        this.current += (target - this.current) * 0.1F;
    }

    float factor(final float partialTick) {
        return Mth.lerp(partialTick, this.previous, this.current);
    }
}

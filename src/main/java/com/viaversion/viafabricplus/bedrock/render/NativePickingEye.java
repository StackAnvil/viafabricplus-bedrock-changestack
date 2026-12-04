/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.util.Mth;

/**
 * The eye height that native picks from. Each tick it moves halfway to the eye height of the current pose, and frames
 * interpolate between the last two ticks. Unlike Java's camera, it moves in the same tick that changes the pose.
 */
final class NativePickingEye {
    private float previous;
    private float current;

    void reset(final float eyeHeight) {
        this.previous = eyeHeight;
        this.current = eyeHeight;
    }

    void tick(final float poseEyeHeight) {
        this.previous = this.current;
        this.current += (poseEyeHeight - this.current) * .5F;
    }

    float height(final float partialTick) {
        return Mth.lerp(partialTick, this.previous, this.current);
    }
}

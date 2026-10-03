/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

/** Native walking distance, independent of Java's local hand bob and limb swing. */
public final class BedrockWalkingAnimation {
    private float distance;
    private float previousDistance;

    public void tick(final float deltaX, final float deltaZ) {
        this.previousDistance = this.distance;
        this.distance += (float) Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }

    public float sample(final float frameAlpha) {
        return sample(this.distance, this.previousDistance, frameAlpha);
    }

    static float sample(final float distance, final float previousDistance, final float frameAlpha) {
        return (distance + frameAlpha * (distance - previousDistance)) * 0.6F;
    }

    public interface Provider {
        BedrockWalkingAnimation bedrockWalkingAnimation();
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

/**
 * Native StopGlidingIntentSystem (1.26.60.5, 0x14b3533b0) ends a glide before the frame's travel, so that frame
 * already moves with air or water physics.
 */
public final class BedrockGlideStop {
    private BedrockGlideStop() {
    }

    /**
     * A jump press stops a glide only when the glide counter exceeds 10. Java's fall-flying ticks count the frames
     * since the start frame, so native ignores a press up to the tenth frame after StartGliding, and Java's
     * press-edge check keeps a held jump from stopping it later.
     */
    public static boolean stopsOnJumpPress(final int fallFlyingTicks) {
        return fallFlyingTicks > 10;
    }
}

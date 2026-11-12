/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

/** Native FinalizeMove callback 0x145dd9980 ground membership update. */
public final class BedrockGroundState {
    private static final float VERTICAL_CONTACT = 0x1.0p-23F;

    private BedrockGroundState() {
    }

    /**
     * A vertical contact sets ground only when moving down. Without one, an exactly zero
     * request keeps the previous state, including negative zero. Any other request clears it.
     */
    public static boolean ground(final boolean previous, final float requestedY, final float resolvedY) {
        if (Math.abs(requestedY - resolvedY) > VERTICAL_CONTACT) {
            return requestedY < 0F;
        }
        return requestedY == 0F && previous;
    }
}

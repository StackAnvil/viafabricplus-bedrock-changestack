/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;

/** Native HasTeleportedFlagComponent filters travel until the physical tick completes. */
public final class BedrockTeleportTravel {
    private boolean teleported;

    public void markTeleported() {
        this.teleported = true;
    }

    public boolean skipsTravel() {
        return this.teleported;
    }

    public void runTick(final Runnable tick) {
        try {
            tick.run();
        } finally {
            this.teleported = false;
        }
    }

    public void capture(final PhysicalState.Builder state) {
        state.capture(Field.TELEPORTED, this.teleported, value -> this.teleported = value);
    }

    private enum Field { TELEPORTED }
}

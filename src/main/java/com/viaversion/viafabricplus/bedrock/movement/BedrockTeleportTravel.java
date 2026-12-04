/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;

/** Native HasTeleportedFlagComponent filters travel until the physical tick completes. */
public final class BedrockTeleportTravel {
    private boolean teleported;

    public void markTeleported() {
        this.teleported = true;
    }

    public boolean skipsTravel() {
        return this.teleported;
    }

    /**
     * Native 1.26.60.5 holds the local player, without travel or gravity, while its chunk is missing. It reports the
     * same position with zero motion until the chunk arrives and then moves on the next tick. A replayed frame checks
     * the chunk again, so a correction received during the wait replays the held frames as normal travel.
     */
    public static boolean waitsForChunk(final Entity player) {
        return !player.level().getChunkSource().hasChunk(SectionPos.blockToSectionCoord(player.getBlockX()),
                SectionPos.blockToSectionCoord(player.getBlockZ()));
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

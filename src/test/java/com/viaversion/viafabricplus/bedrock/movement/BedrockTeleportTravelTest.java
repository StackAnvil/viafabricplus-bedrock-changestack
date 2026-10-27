/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayHistory;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockTeleportTravelTest {
    @Test
    void replaysTheTeleportFilterWithoutSuppressingLaterOrdinaryFrames() {
        final var f = new Fixture();
        f.travel.markTeleported();
        f.tick(40);
        f.tick(41);
        assertEquals(List.of(true, false), f.observations);
        assertTrue(f.history.markDirty(40));
        assertTrue(f.history.replay());
        assertEquals(List.of(true, false, true, false), f.observations);
        assertFalse(f.travel.skipsTravel());
    }

    @Test
    void retainsANewerExternalTeleportWhenAnEarlierFrameIsReplayed() {
        final var f = new Fixture();
        f.tick(40);
        f.travel.markTeleported();
        f.tick(41);
        f.tick(42);
        assertTrue(f.history.markDirty(40));
        assertTrue(f.history.replay());
        assertEquals(List.of(false, true, false, false, true, false), f.observations);
        assertFalse(f.travel.skipsTravel());
    }

    @Test
    void retiresTheMarkerWhenPhysicalExecutionThrows() {
        final var travel = new BedrockTeleportTravel();
        final var failure = new IllegalStateException();
        travel.markTeleported();
        assertSame(failure, assertThrows(IllegalStateException.class, () -> travel.runTick(() -> {
            assertTrue(travel.skipsTravel());
            throw failure;
        })));
        assertFalse(travel.skipsTravel());
    }

    private static final class Fixture {
        private final BedrockTeleportTravel travel = new BedrockTeleportTravel();
        private final List<Boolean> observations = new ArrayList<>();
        private final PhysicalReplayHistory<PhysicalState> history = new PhysicalReplayHistory<>(4,
                this::capture, ignored -> this.capture(), PhysicalState::restore,
                (previous, next) -> next.changesSince(previous)::apply, ignored -> true, ignored -> {}, ignored -> {});

        private PhysicalState capture() {
            final var state = PhysicalState.builder(this.travel);
            this.travel.capture(state);
            return state.build();
        }

        private void tick(final long frame) {
            this.history.begin(frame);
            final Runnable step = () -> this.travel.runTick(() -> this.observations.add(this.travel.skipsTravel()));
            this.history.record(step);
            step.run();
            this.history.complete(frame);
        }
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayHistory;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

final class BedrockTeleportTravelTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void heldFramesTravelWhenACorrectionReplaysThemAfterTheChunkArrives() {
        final AtomicBoolean loaded = new AtomicBoolean();
        final Entity player = mock(Entity.class);
        final Level level = mock(Level.class);
        final ChunkSource chunks = mock(ChunkSource.class);
        when(player.level()).thenReturn(level);
        when(player.getBlockX()).thenReturn(15000);
        when(player.getBlockZ()).thenReturn(-15001);
        when(level.getChunkSource()).thenReturn(chunks);
        when(chunks.hasChunk(anyInt(), anyInt())).thenAnswer(call -> loaded.get()
                && call.getArgument(0, Integer.class) == 937 && call.getArgument(1, Integer.class) == -938);
        final var f = new Fixture(() -> BedrockTeleportTravel.waitsForChunk(player));
        f.tick(40);
        f.tick(41);
        assertEquals(List.of(true, true), f.observations);
        loaded.set(true);
        assertTrue(f.history.markDirty(40));
        assertTrue(f.history.replay());
        assertEquals(List.of(true, true, false, false), f.observations);
    }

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
        private final BooleanSupplier observed;
        private final List<Boolean> observations = new ArrayList<>();
        private final PhysicalReplayHistory<PhysicalState> history = new PhysicalReplayHistory<>(4,
                this::capture, ignored -> this.capture(), PhysicalState::restore,
                (previous, next) -> next.changesSince(previous)::apply, ignored -> true, ignored -> {}, ignored -> {});

        private Fixture() {
            this.observed = this.travel::skipsTravel;
        }

        private Fixture(final BooleanSupplier observed) {
            this.observed = observed;
        }

        private PhysicalState capture() {
            final var state = PhysicalState.builder(this.travel);
            this.travel.capture(state);
            return state.build();
        }

        private void tick(final long frame) {
            this.history.begin(frame);
            final Runnable step = () -> this.travel.runTick(() -> this.observations.add(this.observed.getAsBoolean()));
            this.history.record(step);
            step.run();
            this.history.complete(frame);
        }
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalActorState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalGraphState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayHistory;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.Bootstrap;
import net.raphimc.viabedrock.api.model.MovementCorrectionTiming;
import net.raphimc.viabedrock.api.model.PlayerCorrection;
import net.raphimc.viabedrock.protocol.model.Position2f;
import net.raphimc.viabedrock.protocol.model.Position3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.lang.reflect.Method;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

final class PhysicalCorrectionSchedulingTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @ParameterizedTest
    @EnumSource(CorrectionCase.class)
    void discardsMatchingCorrectionsOnCleanHistoryWhileRetainingFutureCommands(final CorrectionCase example) throws ReflectiveOperationException {
        try (var fixture = new Fixture()) {
            fixture.schedule(example.tick, example.position, example.ground);
            assertEquals(example.replay, fixture.history.needsReplay());
            // A discarded command must also stay absent from a later rewind.
            fixture.history.markDirty(15);
            assertTrue(fixture.history.replay());
            if (example.replay || example.tick > 105) {
                verify(fixture.player).setPos((double) example.position, 1D, 2D);
            } else {
                verify(fixture.player, never()).setPos(anyDouble(), anyDouble(), anyDouble());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {100, 105, 106})
    void aHistoryCommandMaskRetainsMatchingCorrectionsButAnOpenFrameCommandDoesNot(final long priorTick) throws ReflectiveOperationException {
        try (var fixture = new Fixture()) {
            fixture.schedule(priorTick, 200.25F, false);
            fixture.schedule(105, 200F, false);
            assertTrue(fixture.history.replay());
            if (priorTick == 100) {
                final var order = inOrder(fixture.player);
                order.verify(fixture.player).setPos(200.25D, 1D, 2D);
                order.verify(fixture.player).setPos(200D, 1D, 2D);
            } else {
                // A future command waits in history; only the current pending command runs here.
                verify(fixture.player).setPos(priorTick == 105 ? 200.25D : 200D, 1D, 2D);
            }
            verify(fixture.player, times(priorTick == 100 ? 2 : 1)).setPos(anyDouble(), anyDouble(), anyDouble());
        }
    }

    @Test
    void aCompletedPendingCorrectionDoesNotRestoreTheMaskClearedByReplay() throws ReflectiveOperationException {
        try (var fixture = new Fixture()) {
            fixture.schedule(105, 200.25F, false);
            assertTrue(fixture.history.replay());
            fixture.history.complete(21);
            fixture.history.begin(22);
            fixture.schedule(106, 200F, false);
            assertFalse(fixture.history.needsReplay());
            fixture.history.clear();
            fixture.seedHistory();
            fixture.schedule(105, 200F, false);
            assertFalse(fixture.history.needsReplay());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void historicalReplayClearsComparisonMasksIncludingCommandsFromTheOpenFrame(final boolean currentCommand) throws ReflectiveOperationException {
        try (var fixture = new Fixture()) {
            fixture.schedule(100, 200.25F, false);
            if (currentCommand) fixture.schedule(105, 200F, false);
            assertTrue(fixture.history.replay());
            fixture.history.complete(21);
            fixture.history.begin(22);
            clearInvocations(fixture.player);
            fixture.schedule(106, 200F, false);
            assertFalse(fixture.history.needsReplay());
            fixture.history.markDirty(22);
            assertTrue(fixture.history.replay());
            verify(fixture.player, never()).setPos(anyDouble(), anyDouble(), anyDouble());
        }
    }

    private static final class Fixture implements AutoCloseable {
        private final LocalPlayer player = mock(LocalPlayer.class);
        private final ClientLevel level = mock(ClientLevel.class);
        private final UUID uuid = UUID.randomUUID(), lifetime = UUID.randomUUID();
        private final MockedStatic<BedrockActorState> nativeState = mockStatic(BedrockActorState.class);
        private final PhysicalReplayHistory<PhysicalGraphState> history;
        private final Object session;
        private final Method schedule;

        private Fixture() throws ReflectiveOperationException {
            when(this.player.level()).thenReturn(this.level);
            when(this.player.getId()).thenReturn(1);
            when(this.player.getUUID()).thenReturn(this.uuid);
            this.nativeState.when(() -> BedrockActorState.liveLifetime(this.uuid)).thenReturn(this.lifetime);
            final var values = new PhysicalActorState.CorrectionValues(new Position3f(200F, 1F, 2F),
                    new Position3f(.25F, .5F, .75F), false, new Position2f(20F, 70F), null, false, false, null);
            final var target = mock(PhysicalActorState.class);
            when(target.correction()).thenReturn(values);
            final var graph = mock(PhysicalGraphState.class);
            when(graph.correctionTarget(eq(this.player), eq(this.player), any(), anyLong())).thenReturn(target);
            this.history = new PhysicalReplayHistory<>(8, () -> graph, state -> state,
                    state -> {}, (previous, next) -> () -> {}, state -> true, frame -> {}, frame -> {});
            this.seedHistory();
            // Keep the production scheduler and journal together; supply only the captured actor graph.
            final var sessionType = Class.forName(BedrockPhysicalReplay.class.getName() + "$Session");
            final var constructor = sessionType.getDeclaredConstructor(LocalPlayer.class);
            constructor.setAccessible(true);
            this.session = constructor.newInstance(this.player);
            final var historyField = sessionType.getDeclaredField("history");
            historyField.setAccessible(true);
            historyField.set(this.session, this.history);
            this.schedule = sessionType.getDeclaredMethod("scheduleCorrection", PlayerCorrection.class);
            this.schedule.setAccessible(true);
        }

        private void seedHistory() {
            for (long frame = 15; frame <= 20; frame++) {
                this.history.begin(frame);
                this.history.complete(frame);
            }
            this.history.begin(21);
        }

        private void schedule(final long tick, final float position, final boolean ground) throws ReflectiveOperationException {
            this.schedule.invoke(this.session, new PlayerCorrection(1, this.uuid, this.lifetime, 1, -1,
                    new MovementCorrectionTiming(tick, 105, 20, 100, -1),
                    new Position3f(position, 1F, 2F), new Position3f(.25F, .5F, .75F),
                    new Position2f(20F, 70F), null, 0F, 0F, ground));
        }

        @Override
        public void close() {
            this.nativeState.close();
        }
    }

    private enum CorrectionCase {
        CURRENT_MATCH(105, 200F, false, false),
        CURRENT_POSITION(105, 200.25F, false, true),
        CURRENT_GROUND(105, 200F, true, true),
        HISTORICAL_MATCH(100, 200F, false, false),
        HISTORICAL_POSITION(100, 200.25F, false, true),
        FUTURE_POSITION(106, 200.25F, false, false),
        FUTURE_MATCH(106, 200F, false, false);

        private final long tick;
        private final float position;
        private final boolean ground;
        private final boolean replay;

        CorrectionCase(final long tick, final float position, final boolean ground, final boolean replay) {
            this.tick = tick;
            this.position = position;
            this.ground = ground;
            this.replay = replay;
        }
    }
}

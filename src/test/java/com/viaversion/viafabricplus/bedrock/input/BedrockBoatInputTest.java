/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalInput;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec2;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockBoatInputTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void landPaddlingFollowsTheNativeSpeedSeries() {
        // Native 1.26.60.5 boats paddling forward from rest, per-tick speeds from the client's own positions.
        assertSpeeds(0.98F, new float[]{0.1558F, 0.2278F, 0.2969F, 0.3633F, 0.4271F, 0.4883F}); // packed ice
        assertSpeeds(0.6F, new float[]{0.0657F, 0.0715F, 0.0736F, 0.0743F, 0.0746F, 0.0747F}); // stone
    }

    private static void assertSpeeds(final float slip, final float[] nativeSpeeds) {
        for (int tick = 1; tick < nativeSpeeds.length; tick++) {
            // Java's floatBoat keeps slip of the speed, the native friction keeps slip again, and controlBoat adds the force.
            final float speed = nativeSpeeds[tick - 1] * slip * BedrockBoatInput.landFriction(slip) + BedrockBoatInput.landForwardForce(slip);
            assertEquals(nativeSpeeds[tick], speed, 0.001F);
        }
    }

    @Test
    void bedrockBoatsLeaveOnlyTheLocalPlayerWherePushingWouldMoveIt() {
        final var player = mock(LocalPlayer.class);
        final var other = mock(AbstractBoat.class);
        assertFalse(BedrockBoatInput.pushes(player, player, true));
        assertTrue(BedrockBoatInput.pushes(other, player, true));
        assertTrue(BedrockBoatInput.pushes(player, player, false));
    }

    @Test
    void boatReceivesFreshInputBeforeMovementAndReplaysItAfterLiveKeysChange() {
        final var fixture = new Fixture();
        final var step = fixture.step(() -> {
            assertTrue(BedrockBoatInput.prepare(fixture.boat, fixture.player, true));
            verify(fixture.boat).setInput(true, false, true, false);
            PhysicalReplayContext.poll(fixture.input, fixture.input::tick);
        });
        step.record();
        assertEquals(1, fixture.input.polls);
        fixture.input.next = Input.EMPTY;
        clearInvocations(fixture.boat);
        try (final var ignored = PhysicalReplayContext.enter(fixture.level, null, Set.of(fixture.boat))) {
            step.replay();
        }
        assertEquals(1, fixture.input.polls);
        verify(fixture.boat).setInput(true, false, true, false);
    }

    @Test
    void unrelatedOrInactiveVehicleLeavesThePassengerPollUntouched() {
        final var fixture = new Fixture();
        assertFalse(BedrockBoatInput.prepare(fixture.boat, fixture.player, true));
        fixture.step(() -> {
            assertFalse(BedrockBoatInput.prepare(fixture.boat, fixture.player, false));
            when(fixture.boat.getControllingPassenger()).thenReturn(null);
            assertFalse(BedrockBoatInput.prepare(fixture.boat, fixture.player, true));
            when(fixture.boat.getControllingPassenger()).thenReturn(fixture.player);
            when(fixture.boat.isLocalInstanceAuthoritative()).thenReturn(false);
            assertFalse(BedrockBoatInput.prepare(fixture.boat, fixture.player, true));
            when(fixture.boat.isLocalInstanceAuthoritative()).thenReturn(true);
            when(fixture.boat.level()).thenReturn(mock(ClientLevel.class));
            assertFalse(BedrockBoatInput.prepare(fixture.boat, fixture.player, true));
            assertEquals(0, fixture.input.polls);
            PhysicalReplayContext.poll(fixture.input, fixture.input::tick);
        }).record();
        assertEquals(1, fixture.input.polls);
        verify(fixture.boat, never()).setInput(anyBoolean(), anyBoolean(), anyBoolean(), anyBoolean());
    }

    private static final class Fixture {
        private final ClientLevel level = mock(ClientLevel.class);
        private final LocalPlayer player = mock(LocalPlayer.class);
        private final AbstractBoat boat = mock(AbstractBoat.class);
        private final Inputs input = new Inputs();

        private Fixture() {
            this.player.input = this.input;
            when(this.player.isAlive()).thenReturn(true);
            when(this.player.level()).thenReturn(this.level);
            when(this.player.getVehicle()).thenReturn(this.boat);
            when(this.player.getRootVehicle()).thenReturn(this.boat);
            when(this.boat.isAlive()).thenReturn(true);
            when(this.boat.level()).thenReturn(this.level);
            when(this.boat.getControllingPassenger()).thenReturn(this.player);
            when(this.boat.isLocalInstanceAuthoritative()).thenReturn(true);
        }

        private PhysicalReplayContext.PhysicalStep step(final Runnable run) {
            return new PhysicalReplayContext.PhysicalStep(3, Set.of(this.boat), null, List.of(), run);
        }
    }

    private static final class Inputs extends ClientInput implements PhysicalStateAccess.Input {
        private Input next = new Input(true, false, true, false, false, false, false);
        private int polls;

        @Override
        public void tick() {
            this.polls++;
            this.keyPresses = this.next;
            this.moveVector = this.next == Input.EMPTY ? Vec2.ZERO : new Vec2(1F, 1F);
        }

        @Override
        public void restorePhysicalInput(final PhysicalInput value) {
            this.keyPresses = value.keys();
            this.moveVector = new Vec2(value.strafe(), value.forward());
        }
    }
}

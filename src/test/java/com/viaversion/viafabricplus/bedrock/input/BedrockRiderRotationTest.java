/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorDataIds;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockRiderRotationTest {

    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void lockedRiderTakesTheMobVehicleYawAndBodyYaw() {
        final LivingEntity rider = mock(LivingEntity.class);
        final Horse horse = mock(Horse.class);
        when(horse.getYRot()).thenReturn(135F);
        horse.yBodyRot = 120F;

        BedrockRiderRotation.lockToVehicle(rider, horse);

        verify(rider).setYRot(135F);
        verify(rider).setYBodyRot(120F);
    }

    @Test
    void lockedRiderKeepsItsBodyYawOnAVehicleWithoutOne() {
        final LivingEntity rider = mock(LivingEntity.class);
        final Boat boat = mock(Boat.class);
        when(boat.getYRot()).thenReturn(-45F);

        BedrockRiderRotation.lockToVehicle(rider, boat);

        verify(rider).setYRot(-45F);
        verify(rider, never()).setYBodyRot(anyFloat());
    }


    @Test
    void seatLockClampsTheYawToTheLimitAroundTheVehicleYawPlusTheOffset() {
        // Vehicle yaw 90 and offset 30 put the centre at 120. A 45 degree limit allows 75 to 165.
        assertEquals(165F, BedrockRiderRotation.lockedYaw(200F, 120F, 45F, 0F), 1.0E-4F);
        assertEquals(75F, BedrockRiderRotation.lockedYaw(10F, 120F, 45F, 0F), 1.0E-4F);
        assertEquals(140F, BedrockRiderRotation.lockedYaw(140F, 120F, 45F, 0F), 1.0E-4F);
    }

    @Test
    void seatLockTurnsTheRiderWithTheVehicleAndKeepsTheJavaYawContinuous() {
        // The vehicle turned 20 degrees: the rider's relative yaw is kept, then the turn is added.
        assertEquals(130F, BedrockRiderRotation.lockedYaw(110F, 100F, 45F, 20F), 1.0E-4F);
        // A yaw of 710 is 350 after wrapping; the result stays near 710 instead of jumping by a full turn.
        assertEquals(705F, BedrockRiderRotation.lockedYaw(710F, -30F, 15F, 0F), 1.0E-4F);
    }

    @Test
    void zeroLimitHoldsTheRiderOnTheCenter() {
        assertEquals(-60F, BedrockRiderRotation.lockedYaw(-10F, -60F, 0F, 0F), 1.0E-4F);
    }

    @Test
    void seatLockNeedsANonZeroByteAndDefaultsMissingFloatsToZero() {
        assertNull(BedrockRiderRotation.seatLock(null));
        assertNull(BedrockRiderRotation.seatLock(Map.of(ActorDataIds.SEAT_LOCK_PASSENGER_ROTATION, (byte) 0)));
        assertNull(BedrockRiderRotation.seatLock(Map.of(ActorDataIds.SEAT_LOCK_PASSENGER_ROTATION, (short) 1)));
        assertEquals(new BedrockRiderRotation.SeatLock(0F, 0F),
                BedrockRiderRotation.seatLock(Map.of(ActorDataIds.SEAT_LOCK_PASSENGER_ROTATION, (byte) 1)));
        assertEquals(new BedrockRiderRotation.SeatLock(90F, -45F), BedrockRiderRotation.seatLock(Map.of(
                ActorDataIds.SEAT_LOCK_PASSENGER_ROTATION, (byte) 1,
                ActorDataIds.SEAT_LOCK_PASSENGER_ROTATION_DEGREES, 90F,
                ActorDataIds.SEAT_ROTATION_OFFSET_DEGREES, -45F)));
    }

    @Test
    void seatCameraRadiusAppliesOnlyAboveZero() {
        assertEquals(8F, BedrockRiderRotation.cameraRadius(Map.of(ActorDataIds.SEAT_THIRD_PERSON_CAMERA_RADIUS, 8F)));
        assertEquals(0F, BedrockRiderRotation.cameraRadius(Map.of(ActorDataIds.SEAT_THIRD_PERSON_CAMERA_RADIUS, -2F)));
        assertEquals(0F, BedrockRiderRotation.cameraRadius(Map.of()));
    }

}

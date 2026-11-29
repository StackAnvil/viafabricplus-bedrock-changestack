/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.vehicle.boat.Boat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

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

}

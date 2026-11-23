/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.nautilus.Nautilus;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.vehicle.boat.Boat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

final class BedrockVehicleAuthorityTest {

    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void clientMovesOnlyBoatsAndTamedSaddledHorses() {
        assertFalse(BedrockVehicleAuthority.serverMoves(mock(Boat.class)));
        assertFalse(BedrockVehicleAuthority.serverMoves(horse(Horse.class, true, true)));
        assertFalse(BedrockVehicleAuthority.serverMoves(horse(Donkey.class, true, true)));
    }

    @Test
    void serverMovesSaddledMountsThatNativeDoesNotPredict() {
        assertTrue(BedrockVehicleAuthority.serverMoves(mock(Pig.class)));
        assertTrue(BedrockVehicleAuthority.serverMoves(mock(Strider.class)));
        assertTrue(BedrockVehicleAuthority.serverMoves(mock(Nautilus.class)));
        assertTrue(BedrockVehicleAuthority.serverMoves(mock(HappyGhast.class)));
        assertTrue(BedrockVehicleAuthority.serverMoves(horse(Camel.class, true, true)));
    }

    @Test
    void serverMovesHorsesUntilTheyAreTamedAndSaddled() {
        assertTrue(BedrockVehicleAuthority.serverMoves(horse(Horse.class, false, true)));
        assertTrue(BedrockVehicleAuthority.serverMoves(horse(Horse.class, true, false)));
    }

    private static AbstractHorse horse(final Class<? extends AbstractHorse> type, final boolean tamed, final boolean saddled) {
        final AbstractHorse horse = mock(type);
        when(horse.isTamed()).thenReturn(tamed);
        when(horse.isSaddled()).thenReturn(saddled);
        return horse;
    }
}

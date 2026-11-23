/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

/** Which ridden entities a native Bedrock client moves itself. */
public final class BedrockVehicleAuthority {
    private BedrockVehicleAuthority() {}

    /**
     * Native Bedrock predicts boats and tamed, saddled horse-flag mounts. The server moves every other mount,
     * including saddled pigs, striders, camels, nautili and happy ghasts, and the client only interpolates it.
     */
    public static boolean serverMoves(final Entity vehicle) {
        return !(vehicle instanceof AbstractBoat || vehicle instanceof AbstractHorse horse
                && BedrockHorseMovement.isNativeHorse(horse) && horse.isTamed() && horse.isSaddled());
    }
}

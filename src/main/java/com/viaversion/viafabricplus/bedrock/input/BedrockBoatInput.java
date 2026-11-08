/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

/** Gather the controlling passenger's input before the vehicle's movement phase. */
public final class BedrockBoatInput {
    private BedrockBoatInput() {}

    public static void beforeTick(final AbstractBoat boat) {
        prepare(boat, Minecraft.getInstance().player, BedrockInputPermissions.isBedrockConnection());
    }

    static boolean prepare(final AbstractBoat boat, final LocalPlayer player, final boolean bedrock) {
        if (!bedrock || player == null || !player.isAlive() || !boat.isAlive()
                || player.level() != boat.level() || player.getVehicle() != boat || player.getRootVehicle() != boat
                || boat.getControllingPassenger() != player || !boat.isLocalInstanceAuthoritative()
                || !PhysicalReplayContext.pollBeforeVehicle(boat, player.input, player.input::tick)) return false;
        final var keys = player.input.keyPresses;
        boat.setInput(keys.left(), keys.right(), keys.forward(), keys.backward());
        return true;
    }
}

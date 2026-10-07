/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockFlightMotion;
import com.viaversion.viafabricplus.bedrock.input.BedrockMovementEffects;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.Minecraft;
import net.raphimc.viabedrock.api.model.FlightMovement;

public final class BedrockFlightPhysics {
    private BedrockFlightPhysics() {}

    public static boolean applies(final LocalPlayer player) {
        return BedrockInputPermissions.isBedrockConnection() && player.getAbilities().flying
                && Minecraft.getInstance().getCameraEntity() == player && !player.isPassenger()
                && BedrockMovementEffects.flightContext(player.getId()) != null;
    }

    public static void applyInput(final LocalPlayer player) {
        if (!applies(player)) {
            return;
        }
        ((IBedrockFlightMotion) player).viaFabricPlusBedrock$prepareFlightInput(player.xxa, player.zza);
        final var motion = player.getDeltaMovement();
        // Java has no independent slow ascent/descent bindings. Its filtered jump/sneak requests match normal native flight.
        final float vertical = FlightMovement.verticalInput((float) motion.y, player.xxa, player.zza, true,
                player.input.keyPresses.jump(), player.input.keyPresses.shift(), false, false,
                BedrockMovementEffects.flightContext(player.getId()));
        player.setDeltaMovement(motion.x, vertical, motion.z);
    }
}

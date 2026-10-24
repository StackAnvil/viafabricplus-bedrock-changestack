/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

/** Raw input polling is recorded separately from posture, item-use scaling, and automatic jumping. */
public record PhysicalInput(Input keys, float strafe, float forward) {
    public static PhysicalInput capture(final ClientInput input) {
        return new PhysicalInput(input.keyPresses, input.getMoveVector().x, input.getMoveVector().y);
    }

    public void restore(final ClientInput input) {
        ((PhysicalStateAccess.Input) input).restorePhysicalInput(this);
    }
}

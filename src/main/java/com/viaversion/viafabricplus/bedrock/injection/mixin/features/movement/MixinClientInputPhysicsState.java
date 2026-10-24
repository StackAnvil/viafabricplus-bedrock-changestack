/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalInput;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ClientInput.class)
public abstract class MixinClientInputPhysicsState implements PhysicalStateAccess.Input {
    @Shadow public Input keyPresses;
    @Shadow protected Vec2 moveVector;

    @Override
    public void restorePhysicalInput(final PhysicalInput value) {
        this.keyPresses = value.keys();
        this.moveVector = new Vec2(value.strafe(), value.forward());
    }
}

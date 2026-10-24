/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.input.BedrockPhysicalReplay;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class MixinClientLevelPhysicsReplay {
    @Inject(method = "tickEntities", at = @At("HEAD"))
    private void captureBeforeEntitySimulation(final CallbackInfo ci) {
        BedrockActorState.beforePhysics((ClientLevel) (Object) this);
        BedrockPhysicalReplay.preparePhysics((ClientLevel) (Object) this);
    }

    @WrapMethod(method = "tickNonPassenger")
    private void recordRoot(final Entity actor, final Operation<Void> original) {
        BedrockPhysicalReplay.rootTick((ClientLevel) (Object) this, actor, () -> original.call(actor));
    }

    @WrapMethod(method = "tickPassenger")
    private void recordPassenger(final Entity vehicle, final Entity passenger, final Operation<Void> original) {
        BedrockPhysicalReplay.passengerTick((ClientLevel) (Object) this, vehicle, passenger, () -> original.call(vehicle, passenger));
    }
}

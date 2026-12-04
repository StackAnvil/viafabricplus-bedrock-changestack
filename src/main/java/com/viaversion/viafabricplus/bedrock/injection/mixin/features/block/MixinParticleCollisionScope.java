/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.block.ParticleBlockCollisions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ParticleEngine.class)
public abstract class MixinParticleCollisionScope {
    @Shadow protected ClientLevel level;

    @WrapMethod(method = "tick")
    private void shareBlockCollisionsDuringTick(final Operation<Void> original) {
        ParticleBlockCollisions.begin(this.level);
        try {
            original.call();
        } finally {
            ParticleBlockCollisions.end();
        }
    }
}

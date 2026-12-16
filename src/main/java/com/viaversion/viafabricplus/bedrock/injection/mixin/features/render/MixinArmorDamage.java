/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAttachables;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinArmorDamage implements BedrockPlayerAttachables.DamageState {
    @Unique private int bedrock$revealUntil;

    @Inject(method = "handleDamageEvent", at = @At("HEAD"))
    private void revealArmor(final DamageSource source, final CallbackInfo ci) {
        if ((Object) this instanceof Avatar avatar) {
            this.bedrock$revealUntil = avatar.tickCount + 100;
        }
    }

    @Override
    public int bedrockArmorRevealUntil() {
        return this.bedrock$revealUntil;
    }
}

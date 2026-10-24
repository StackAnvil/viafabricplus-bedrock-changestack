/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LivingEntity.SwingState.class)
public abstract class MixinSwingPhysicsState implements PhysicalStateAccess.MotionAnimation {
    @Shadow private LivingEntity.SwingDescription currentSwing;
    @Shadow private int ticks;
    @Shadow private float oldAnimation;
    @Shadow private float animation;

    @Override
    public void captureMotionAnimation(final PhysicalState.Builder state) {
        state.capture(Field.CURRENT_SWING, this.currentSwing, value -> this.currentSwing = value);
        state.capture(Field.TICKS, this.ticks, value -> this.ticks = value);
        state.capture(Field.OLD_ANIMATION, this.oldAnimation, value -> this.oldAnimation = value);
        state.capture(Field.ANIMATION, this.animation, value -> this.animation = value);
    }

    private enum Field {
        CURRENT_SWING, TICKS, OLD_ANIMATION, ANIMATION
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(WalkAnimationState.class)
public abstract class MixinWalkPhysicsState implements PhysicalStateAccess.MotionAnimation {
    @Shadow private float speedOld;
    @Shadow private float speed;
    @Shadow private float position;
    @Shadow private float positionScale;

    @Override
    public void captureMotionAnimation(final PhysicalState.Builder state) {
        state.capture(Field.SPEED_OLD, this.speedOld, value -> this.speedOld = value);
        state.capture(Field.SPEED, this.speed, value -> this.speed = value);
        state.capture(Field.POSITION, this.position, value -> this.position = value);
        state.capture(Field.POSITION_SCALE, this.positionScale, value -> this.positionScale = value);
    }

    private enum Field {
        SPEED_OLD, SPEED, POSITION, POSITION_SCALE
    }
}

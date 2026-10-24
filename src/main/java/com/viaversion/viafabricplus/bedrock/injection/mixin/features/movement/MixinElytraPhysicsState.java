/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalState;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalStateAccess;
import net.minecraft.world.entity.ElytraAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ElytraAnimationState.class)
public abstract class MixinElytraPhysicsState implements PhysicalStateAccess.MotionAnimation {
    @Shadow private float rotX;
    @Shadow private float rotY;
    @Shadow private float rotZ;
    @Shadow private float rotXOld;
    @Shadow private float rotYOld;
    @Shadow private float rotZOld;

    @Override
    public void captureMotionAnimation(final PhysicalState.Builder state) {
        state.capture(Field.ROT_X, this.rotX, value -> this.rotX = value);
        state.capture(Field.ROT_Y, this.rotY, value -> this.rotY = value);
        state.capture(Field.ROT_Z, this.rotZ, value -> this.rotZ = value);
        state.capture(Field.ROT_X_OLD, this.rotXOld, value -> this.rotXOld = value);
        state.capture(Field.ROT_Y_OLD, this.rotYOld, value -> this.rotYOld = value);
        state.capture(Field.ROT_Z_OLD, this.rotZOld, value -> this.rotZOld = value);
    }

    private enum Field {
        ROT_X, ROT_Y, ROT_Z, ROT_X_OLD, ROT_Y_OLD, ROT_Z_OLD
    }
}

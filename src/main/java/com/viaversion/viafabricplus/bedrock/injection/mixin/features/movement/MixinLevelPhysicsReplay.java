/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelAccessor.class)
public interface MixinLevelPhysicsReplay {
    @Inject(method = "getGameTime", at = @At("HEAD"), cancellable = true)
    private void useRecordedPhysicalTime(final CallbackInfoReturnable<Long> cir) {
        if ((Object) this instanceof Level level) {
            final Long time = PhysicalReplayContext.gameTime(level);
            if (time != null) cir.setReturnValue(time);
        }
    }
}

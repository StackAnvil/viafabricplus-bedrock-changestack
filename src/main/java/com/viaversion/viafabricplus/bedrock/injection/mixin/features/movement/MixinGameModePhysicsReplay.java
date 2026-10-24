/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPlayerGameMode.class)
public abstract class MixinGameModePhysicsReplay {
    @Shadow private GameType localPlayerMode;

    @ModifyReturnValue(method = "getPlayerMode", at = @At("RETURN"))
    private GameType useRecordedGameMode(final GameType live) {
        return PhysicalReplayContext.gameMode(live);
    }

    @ModifyReturnValue(method = "isSpectator", at = @At("RETURN"))
    private boolean useRecordedSpectatorMode(final boolean live) {
        return PhysicalReplayContext.gameMode(this.localPlayerMode) == GameType.SPECTATOR;
    }
}

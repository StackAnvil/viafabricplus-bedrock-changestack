/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
public abstract class MixinTridentItem {

    // A grounded native riptide launch moves by its whole impulse; the resting fall motion does not reduce it.
    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;push(DDD)V"), require = 1, allow = 1)
    private void launchNativeRiptideFromRest(final Player player, final double x, final double y, final double z, final Operation<Void> original) {
        if (player instanceof LocalPlayer && BedrockInputPermissions.isBedrockConnection() && player.onGround()) {
            final Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, 0D, motion.z);
        }
        original.call(player, x, y, z);
    }

    // Native then applies ground friction after that move. Java first lifts the player 1.2 blocks,
    // which leaves the predicted launch above the server position.
    @WrapWithCondition(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"), require = 1, allow = 1)
    private boolean skipJavaRiptideGroundLift(final Player player, final MoverType type, final Vec3 movement) {
        return !(player instanceof LocalPlayer) || !BedrockInputPermissions.isBedrockConnection();
    }

}

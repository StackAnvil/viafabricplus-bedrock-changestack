/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockPhysicalReplay;
import com.viaversion.viafabricplus.bedrock.movement.BedrockGeyserPhysics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.PotentSulfurBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Predicate;

@Mixin(PotentSulfurBlockEntity.class)
public abstract class MixinPotentSulfurBlockEntity {

    @Inject(method = "lambda$static$5", at = @At("HEAD"))
    private static void admitNativeLocalTravel(final Level level, final BlockPos position, final BlockState state,
                                               final PotentSulfurBlockEntity blockEntity, final CallbackInfo ci) {
        BedrockPhysicalReplay.worldPhysics(level, () -> BedrockGeyserPhysics.admit(level, position));
    }

    @WrapOperation(method = "lambda$static$5", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static <T extends Entity> List<T> excludeNativeLocalTravel(final Level level, final Class<T> type, final AABB box,
                                                                      final Predicate<? super T> predicate, final Operation<List<T>> original) {
        // Core applies native lift during local travel. Java's block ticker must not add a second impulse or reset fall distance.
        return original.call(level, type, box, (Predicate<T>) entity -> predicate.test(entity)
                && !(entity instanceof LocalPlayer && BedrockInputPermissions.isBedrockConnection()));
    }

}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Mixin(Consumable.class)
public abstract class MixinConsumable {

    @WrapOperation(method = "onConsume", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getAllOfType(Ljava/lang/Class;)Ljava/util/stream/Stream;"))
    private <T> Stream<T> predictNativeHungerWithoutReplacementItems(final ItemStack item, final Class<T> type,
            final Operation<Stream<T>> original, @Local(argsOnly = true) final LivingEntity entity) {
        final Stream<T> listeners = original.call(item, type);
        if (entity instanceof LocalPlayer && BedrockInputPermissions.isBedrockConnection()) {
            // Native predicts hunger while retaining the old stack until server authority arrives.
            return listeners.filter(listener -> listener instanceof FoodProperties);
        }
        return listeners;
    }

    @WrapWithCondition(method = "onConsume", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V"))
    private boolean retainServerItemCount(final ItemStack item, final int amount, final LivingEntity entity) {
        return !(entity instanceof LocalPlayer) || !BedrockInputPermissions.isBedrockConnection();
    }
}

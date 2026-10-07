/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPicking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

@Mixin(LocalPlayer.class)
public abstract class MixinNativeActorPickingLocalPlayer {
    @ModifyExpressionValue(method = "raycastHitResult", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
    private Predicate<Entity> nativeAttackRangeTargets(final Predicate<Entity> original, final float partialTick, final Entity camera) {
        return BedrockActorPicking.filter(original, camera);
    }

    @ModifyExpressionValue(method = "pick", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
    private static Predicate<Entity> nativeInteractionTargets(final Predicate<Entity> original, final Entity camera,
                                                             final double blockReach, final double entityReach, final float partialTick) {
        return BedrockActorPicking.filter(original, camera);
    }
}

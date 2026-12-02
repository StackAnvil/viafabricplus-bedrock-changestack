/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.input.BedrockItemUse;
import com.viaversion.viafabricplus.bedrock.inventory.BedrockBucketInteraction;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MixinBucketInteraction {

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void collectBedrockFluid(final Player player, final InteractionHand hand,
                                    final CallbackInfoReturnable<InteractionResult> cir) {
        if (!BedrockInputPermissions.isBedrockConnection()
                || hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).is(Items.BUCKET)
                || !(player instanceof LocalPlayer localPlayer) || player.isSpectator()) {
            return;
        }
        final Vec3 eye = player.getEyePosition();
        final Vec3 end = eye.add(player.getViewVector(1F).scale(player.blockInteractionRange()));
        final var hit = BedrockBucketInteraction.sourceHit(player.level(), eye, end, CollisionContext.of(player));
        if (hit == null) {
            return;
        }
        // Java sends fluid pickup as use-in-air. Bedrock requires the source block hit.
        ((MultiPlayerGameMode) (Object) this).useItemOn(localPlayer, hand, hit);
        BedrockItemUse.pickedUpFluid();
        cir.setReturnValue(InteractionResult.SUCCESS);
    }
}

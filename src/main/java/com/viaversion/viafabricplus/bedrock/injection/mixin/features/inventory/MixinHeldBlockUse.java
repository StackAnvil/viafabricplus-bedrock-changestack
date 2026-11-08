/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockItemUse;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPlayerGameMode.class)
public abstract class MixinHeldBlockUse {
    @WrapOperation(method = "performUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;isSecondaryUseActive()Z"))
    private boolean suppressBlockInteraction(final LocalPlayer player, final Operation<Boolean> original) {
        return BedrockItemUse.suppressInteraction() || original.call(player);
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void restrictSnappedTargets(final LocalPlayer player, final InteractionHand hand, final BlockHitResult hit,
                                       final CallbackInfoReturnable<InteractionResult> cir) {
        if (!BedrockItemUse.allows(hit.getBlockPos(), player.level().getBlockState(hit.getBlockPos()))) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "performUseItemOn", at = @At("HEAD"))
    private void beginLocalPrediction(final LocalPlayer player, final InteractionHand hand, final BlockHitResult hit,
                                      final CallbackInfoReturnable<InteractionResult> cir) {
        BedrockItemUse.beginPrediction(hit);
    }

    @Inject(method = "performUseItemOn", at = @At("RETURN"))
    private void retainLocalResult(final LocalPlayer player, final InteractionHand hand, final BlockHitResult hit,
                                  final CallbackInfoReturnable<InteractionResult> cir) {
        BedrockItemUse.predicted(cir.getReturnValue().consumesAction());
    }

    @WrapOperation(method = "startPrediction", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void sendLocalItemPrediction(final ClientPacketListener connection, final Packet<?> packet, final Operation<Void> original) {
        if (packet instanceof ServerboundUseItemOnPacket use) {
            BedrockItemUse.sendPrediction(use.sequence());
        } else if (packet instanceof ServerboundUseItemPacket use) {
            // Local item prediction has finished; send its result before the concluding use packet.
            BedrockItemUse.sendItemPrediction(use.sequence(), use.hand());
        }
        original.call(connection, packet);
    }

}

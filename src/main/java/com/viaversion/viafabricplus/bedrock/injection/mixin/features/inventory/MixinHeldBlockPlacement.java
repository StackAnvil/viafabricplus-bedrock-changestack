/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.viaversion.viafabricplus.bedrock.input.BedrockItemUse;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class MixinHeldBlockPlacement {
    @Inject(method = "place", at = @At("RETURN"))
    private void retainTrapdoorOrientation(final BlockPlaceContext context, final CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getPlayer() == Minecraft.getInstance().player) {
            BedrockItemUse.buildAttempt(context.getClickedPos(), cir.getReturnValue().consumesAction(),
                    context.getLevel().isOutsideBuildHeight(context.getClickedPos()), context.getPlayer().isShiftKeyDown());
        }
        if (cir.getReturnValue().consumesAction() && context.getPlayer() == Minecraft.getInstance().player) {
            final var support = context.replacingClickedOnBlock() ? context.getClickedPos()
                : context.getClickedPos().relative(context.getClickedFace().getOpposite());
            BedrockItemUse.placed(context.getLevel().getBlockState(context.getClickedPos()), support, context.getClickLocation());
        }
    }
}

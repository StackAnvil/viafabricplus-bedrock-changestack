/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.moreculling;

import com.viaversion.viafabricplus.bedrock.block.BedrockBlockOcclusion;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class MixinMoreCullingOcclusion {
    @Inject(method = "moreculling$getFaceCullingShape", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void nativeOcclusion(final Direction direction, final CallbackInfoReturnable<VoxelShape> cir) {
        cir.setReturnValue(BedrockBlockOcclusion.select((BlockState) (Object) this, direction, cir.getReturnValue()));
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockFenceShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class MixinFenceBlockState {
    @Inject(method = {"getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        "getInteractionShape"}, at = @At("HEAD"), cancellable = true)
    private void nativeOutline(final BlockGetter level, final BlockPos pos, final CallbackInfoReturnable<VoxelShape> cir) {
        final var geometry = BedrockFenceShapes.current((BlockState) (Object) this);
        if (geometry != null) cir.setReturnValue(BedrockFenceShapes.outline(geometry, pos));
    }

    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void nativeOutlineWithContext(final BlockGetter level, final BlockPos pos, final CollisionContext context, final CallbackInfoReturnable<VoxelShape> cir) {
        final var geometry = BedrockFenceShapes.current((BlockState) (Object) this);
        if (geometry != null) cir.setReturnValue(BedrockFenceShapes.outline(geometry, pos));
    }

    @Inject(method = {"getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        "getBlockSupportShape"}, at = @At("HEAD"), cancellable = true)
    private void nativeCollision(final BlockGetter level, final BlockPos pos, final CallbackInfoReturnable<VoxelShape> cir) {
        final var geometry = BedrockFenceShapes.current((BlockState) (Object) this);
        if (geometry != null) cir.setReturnValue(BedrockFenceShapes.collision(geometry, pos));
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void nativeCollisionWithContext(final BlockGetter level, final BlockPos pos, final CollisionContext context, final CallbackInfoReturnable<VoxelShape> cir) {
        final var geometry = BedrockFenceShapes.current((BlockState) (Object) this);
        if (geometry != null) cir.setReturnValue(BedrockFenceShapes.collision(geometry, pos));
    }

    @Inject(method = "getVisualShape", at = @At("HEAD"), cancellable = true)
    private void nativeCamera(final BlockGetter level, final BlockPos pos, final CollisionContext context, final CallbackInfoReturnable<VoxelShape> cir) {
        final var geometry = BedrockFenceShapes.current((BlockState) (Object) this);
        if (geometry != null) cir.setReturnValue(BedrockFenceShapes.camera(geometry, pos));
    }
}

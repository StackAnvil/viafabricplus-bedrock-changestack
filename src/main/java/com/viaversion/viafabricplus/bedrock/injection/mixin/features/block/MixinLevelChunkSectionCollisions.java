/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.ParticleBlockCollisions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps a section's large-collision positions for particle collisions until its blocks change. */
@Mixin(LevelChunkSection.class)
public abstract class MixinLevelChunkSectionCollisions implements ParticleBlockCollisions.Cache {
    @Unique private ParticleBlockCollisions.Cached viaFabricPlusBedrock$largeCollisions;

    @Override
    public ParticleBlockCollisions.Cached viaFabricPlusBedrock$largeCollisions() {
        return this.viaFabricPlusBedrock$largeCollisions;
    }

    @Override
    public void viaFabricPlusBedrock$largeCollisions(final ParticleBlockCollisions.Cached cached) {
        this.viaFabricPlusBedrock$largeCollisions = cached;
    }

    // World generation sets blocks through here, so this avoids allocating a callback for each one.
    @ModifyVariable(method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
        at = @At("HEAD"), argsOnly = true)
    private BlockState forgetLargeCollisions(final BlockState state) {
        this.viaFabricPlusBedrock$largeCollisions = null;
        return state;
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void forgetLargeCollisionsOnRead(final FriendlyByteBuf buffer, final CallbackInfo ci) {
        this.viaFabricPlusBedrock$largeCollisions = null;
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vorbis I allows a codebook with no entries. libvorbis and FFmpeg accept such setup
 * headers, but JOrbis 0.0.17 builds zero-length decode arrays and indexes them. An
 * unused one-entry book has the same empty decode tree, so streams that never read
 * the book decode unchanged. Other codebook shapes keep the original behavior.
 */
@Mixin(targets = "com.jcraft.jorbis.CodeBook", remap = false)
public abstract class MixinJOrbisCodeBook {
    @Inject(method = "init_decode", at = @At("HEAD"))
    private void viaFabricPlusBedrock$admitEmptyCodebook(@Coerce final Object book, final CallbackInfoReturnable<Integer> cir) {
        final var codebook = (JOrbisStaticCodeBookAccess) book;
        if (codebook.viaFabricPlusBedrock$entries() == 0 && codebook.viaFabricPlusBedrock$mapType() == 0) {
            codebook.viaFabricPlusBedrock$setEntries(1);
            codebook.viaFabricPlusBedrock$setLengthList(new int[1]);
        }
    }
}

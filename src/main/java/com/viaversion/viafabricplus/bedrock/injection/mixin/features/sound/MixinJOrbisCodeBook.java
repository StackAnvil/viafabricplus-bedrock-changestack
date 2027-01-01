/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockSoundFile;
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
        if (!BedrockSoundFile.decodingVorbis()) return;
        final var codebook = (JOrbisStaticCodeBookAccess) book;
        if (codebook.viaFabricPlusBedrock$entries() == 0 && codebook.viaFabricPlusBedrock$mapType() == 0) {
            codebook.viaFabricPlusBedrock$setEntries(1);
            codebook.viaFabricPlusBedrock$setLengthList(new int[1]);
        }
    }
}

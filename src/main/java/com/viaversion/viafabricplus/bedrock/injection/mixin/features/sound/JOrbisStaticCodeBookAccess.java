/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.jcraft.jorbis.StaticCodeBook", remap = false)
public interface JOrbisStaticCodeBookAccess {
    @Accessor("entries")
    int viaFabricPlusBedrock$entries();

    @Accessor("entries")
    void viaFabricPlusBedrock$setEntries(int entries);

    @Accessor("maptype")
    int viaFabricPlusBedrock$mapType();

    @Accessor("lengthlist")
    void viaFabricPlusBedrock$setLengthList(int[] lengths);
}

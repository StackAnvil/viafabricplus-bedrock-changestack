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
    int bedrock$entries();

    @Accessor("entries")
    void bedrock$setEntries(int entries);

    @Accessor("maptype")
    int bedrock$mapType();

    @Accessor("lengthlist")
    void bedrock$setLengthList(int[] lengths);
}

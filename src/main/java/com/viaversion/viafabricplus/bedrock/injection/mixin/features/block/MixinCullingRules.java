/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockCullingRules;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.util.List;

@Mixin({CuboidFace.class, BakedQuad.class})
public abstract class MixinCullingRules implements BedrockCullingRules {
    @Unique
    private List<CustomBlockCulling.Rule> viaFabricPlusBedrock$cullingRules = List.of();

    @Override
    public List<CustomBlockCulling.Rule> viaFabricPlusBedrock$cullingRules() {
        return this.viaFabricPlusBedrock$cullingRules;
    }

    @Override
    public void viaFabricPlusBedrock$cullingRules(final List<CustomBlockCulling.Rule> rules) {
        this.viaFabricPlusBedrock$cullingRules = List.copyOf(rules);
    }
}

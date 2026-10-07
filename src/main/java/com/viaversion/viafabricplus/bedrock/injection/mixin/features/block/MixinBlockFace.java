/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.util.List;

@Mixin({CuboidFace.class, BakedQuad.class})
public abstract class MixinBlockFace implements BedrockBlockFace {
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
    @Unique
    private CustomBlockLighting viaFabricPlusBedrock$lighting;

    @Override
    public CustomBlockLighting viaFabricPlusBedrock$lighting() {
        return this.viaFabricPlusBedrock$lighting;
    }

    @Override
    public void viaFabricPlusBedrock$lighting(final CustomBlockLighting lighting) {
        this.viaFabricPlusBedrock$lighting = lighting;
    }
}


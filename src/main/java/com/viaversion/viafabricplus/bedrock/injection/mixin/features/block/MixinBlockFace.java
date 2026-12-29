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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import net.pistonmaster.stackanvil.blocks.CustomBlockLighting;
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


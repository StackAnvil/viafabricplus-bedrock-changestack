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

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.block.BedrockBlockOffsets;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.Properties.class)
public abstract class MixinBlockBehaviour_Properties {
    @Shadow
    private BlockBehaviour.OffsetFunction offsetFunction;

    @Inject(method = "offsetType", at = @At("RETURN"))
    private void fixBlockOffsets(final BlockBehaviour.OffsetType type, final CallbackInfoReturnable<BlockBehaviour.Properties> cir) {
        if (type == BlockBehaviour.OffsetType.NONE) return;
        final BlockBehaviour.OffsetFunction javaOffset = this.offsetFunction;
        // Properties are built before the player chooses a server. Decide per lookup,
        // so switching between Java and Bedrock never leaves a global native offset behind.
        this.offsetFunction = (state, pos) -> {
            if (!ViaFabricPlus.api().targetVersion().equals(BedrockProtocolVersion.BEDROCK_LATEST))
                return javaOffset.evaluate(state, pos);
            final boolean bamboo = state.getBlock() instanceof BambooStalkBlock;
            return BedrockBlockOffsets.offset(pos, type, bamboo,
                    bamboo && state.getValue(BambooStalkBlock.AGE) == BambooStalkBlock.AGE_THICK_BAMBOO);
        };
    }
}

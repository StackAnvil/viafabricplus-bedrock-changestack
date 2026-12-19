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

import com.viaversion.viafabricplus.bedrock.block.BedrockMovingPistonBlockEntity;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MovingPistonBlock.class)
public abstract class MixinBedrockMovingPistonBlock {
    @Inject(method = "newBlockEntity", at = @At("RETURN"), cancellable = true)
    private void createNativeMovingBlock(final BlockPos position, final BlockState state,
                                        final CallbackInfoReturnable<BlockEntity> cir) {
        // Java normally creates this entity from a local piston block event.
        // Bedrock instead supplies the carried state through block entity data.
        if (cir.getReturnValue() == null && BedrockInputPermissions.isBedrockConnection()) {
            cir.setReturnValue(new BedrockMovingPistonBlockEntity(position, state));
        }
    }
}

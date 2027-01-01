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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.client.model.animal.parrot.ParrotModel;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ParrotModel.class)
public abstract class MixinBedrockParrotDance {

    @ModifyExpressionValue(method = "getPose", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/animal/parrot/Parrot;isPartyParrot()Z"))
    private static boolean viaFabricPlusBedrock$recordDance(final boolean vanilla, @Local(argsOnly = true) final Parrot parrot) {
        final var actor = BedrockActorState.state(parrot.getUUID());
        return actor != null ? actor.flags().contains(ActorFlags.DANCING) : vanilla;
    }

}

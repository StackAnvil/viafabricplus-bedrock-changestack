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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.item;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.Minecraft;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Consumable.class)
public abstract class MixinConsumable {

    @WrapOperation(method = "canConsume", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canEat(Z)Z"))
    private boolean allowPeacefulBedrockFood(final Player player, final boolean canAlwaysEat, final Operation<Boolean> original) {
        final boolean peaceful = player.level().isClientSide() && BedrockInputPermissions.isBedrockConnection()
                && player.level().getDifficulty() == Difficulty.PEACEFUL;
        return original.call(player, canAlwaysEat || peaceful);
    }

    /**
     * The native client spawns eating crumbs only for the server's FEED actor event, which ViaBedrock translates. Java
     * spawns its own crumbs for any entity that uses food, so other eaters would show both.
     */
    @WrapWithCondition(method = "emitParticlesAndSounds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;spawnItemParticles(Lnet/minecraft/world/item/ItemStack;I)V"))
    private boolean leaveRemoteCrumbsToNativeFeedEvents(final LivingEntity entity, final ItemStack stack, final int count) {
        return !entity.level().isClientSide() || entity == Minecraft.getInstance().player
                || !BedrockInputPermissions.isBedrockConnection();
    }

}

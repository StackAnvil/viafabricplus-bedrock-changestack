/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.BedrockPlayerPosture;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Avatar.class)
public abstract class MixinAvatar {

    @ModifyReturnValue(method = "getDefaultDimensions", at = @At("RETURN"))
    private EntityDimensions useNativeCrouchingHeight(final EntityDimensions dimensions, final Pose pose) {
        return pose == Pose.CROUCHING && BedrockInputPermissions.isBedrockConnection()
                ? new EntityDimensions(dimensions.width(), BedrockPlayerPosture.CROUCHING_HEIGHT,
                        dimensions.eyeHeight(), dimensions.attachments(), dimensions.fixed()) : dimensions;
    }

}

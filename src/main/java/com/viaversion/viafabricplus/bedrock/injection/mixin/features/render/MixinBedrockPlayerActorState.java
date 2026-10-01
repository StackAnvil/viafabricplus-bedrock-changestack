/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerActorState;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.minecraft.entitydata.EntityData;
import net.raphimc.viabedrock.api.model.entity.Entity;
import net.raphimc.viabedrock.api.model.entity.PlayerEntity;
import net.raphimc.viabedrock.protocol.model.EntityProperties;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = Entity.class, remap = false)
public abstract class MixinBedrockPlayerActorState {
    @Shadow @Final protected UserConnection user;

    @Inject(
            method =
                    "updateEntityData([Lcom/viaversion/viaversion/api/minecraft/entitydata/EntityData;Ljava/util/List;)V",
            at = @At("TAIL"))
    private void publishPlayerAnimationState(
            final EntityData[] entityData,
            final List<EntityData> javaEntityData,
            final CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity player)
            BedrockPlayerActorState.update(this.user, player);
    }

    @Inject(method = "translateEntityProperties", at = @At("TAIL"))
    private void publishPlayerProperties(final EntityProperties properties, final List<EntityData> javaEntityData, final CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity player)
            BedrockPlayerActorState.update(this.user, player);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void removePlayerAnimationState(final CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity player)
            BedrockPlayerActorState.remove(this.user, player);
    }
}

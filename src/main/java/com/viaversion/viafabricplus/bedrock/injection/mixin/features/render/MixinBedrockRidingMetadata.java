/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockRidingAnchors;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.minecraft.entitydata.EntityData;
import java.util.List;
import net.raphimc.viabedrock.api.model.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, remap = false)
public abstract class MixinBedrockRidingMetadata {
    @Shadow @Final protected UserConnection user;

    @Inject(method = "updateEntityData([Lcom/viaversion/viaversion/api/minecraft/entitydata/EntityData;Ljava/util/List;)V", at = @At("TAIL"))
    private void publishRiderMetadata(final EntityData[] metadata, final List<EntityData> javaMetadata, final CallbackInfo ci) {
        BedrockRidingAnchors.update(this.user, (Entity) (Object) this);
    }

    @Inject(method = "setMountEntityRuntimeId", at = @At("TAIL"))
    private void publishMount(final long runtimeId, final CallbackInfo ci) {
        BedrockRidingAnchors.update(this.user, (Entity) (Object) this);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void removeRider(final CallbackInfo ci) {
        BedrockRidingAnchors.remove(this.user, (Entity) (Object) this);
    }
}

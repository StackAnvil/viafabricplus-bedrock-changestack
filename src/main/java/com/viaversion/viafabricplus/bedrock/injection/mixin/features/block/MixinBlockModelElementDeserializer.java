/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.block.BedrockBlockModelBounds;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.resources.model.cuboid.CuboidModelElement$Deserializer")
public abstract class MixinBlockModelElementDeserializer {

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private static void readNativePosition(final JsonObject element, final String key, final CallbackInfoReturnable<Vector3f> cir) {
        final Vector3f position = BedrockBlockModelBounds.position(element, key);
        if (position != null) {
            cir.setReturnValue(position);
        }
    }
}

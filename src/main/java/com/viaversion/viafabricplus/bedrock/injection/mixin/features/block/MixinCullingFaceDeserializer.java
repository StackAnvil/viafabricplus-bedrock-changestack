/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.google.gson.JsonElement;
import com.google.gson.JsonDeserializationContext;
import com.viaversion.viafabricplus.bedrock.block.BedrockCullingRules;
import com.viaversion.viaversion.libs.gson.JsonParser;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.reflect.Type;

@Mixin(targets = "net.minecraft.client.resources.model.cuboid.CuboidFace$Deserializer")
public abstract class MixinCullingFaceDeserializer {
    @Inject(method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/client/resources/model/cuboid/CuboidFace;", at = @At("RETURN"))
    private void readNativeCulling(final JsonElement json, final Type type, final JsonDeserializationContext context,
                                   final CallbackInfoReturnable<CuboidFace> cir) {
        final JsonElement rules = json.getAsJsonObject().get(CustomBlockCulling.KEY);
        if (rules != null) {
            ((BedrockCullingRules) (Object) cir.getReturnValue()).viaFabricPlusBedrock$cullingRules(CustomBlockCulling.rules(JsonParser.parseString(rules.toString())));
        }
    }
}

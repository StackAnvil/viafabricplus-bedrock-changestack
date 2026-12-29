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

import net.raphimc.viabedrock.api.model.BlockLightingJson;
import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import com.google.gson.JsonElement;
import com.google.gson.JsonDeserializationContext;
import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import net.pistonmaster.stackanvil.blocks.CustomBlockLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.reflect.Type;

@Mixin(targets = "net.minecraft.client.resources.model.cuboid.CuboidFace$Deserializer")
public abstract class MixinBlockFaceDeserializer {
    @Inject(method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/client/resources/model/cuboid/CuboidFace;", at = @At("RETURN"))
    private void readNativeFace(final JsonElement json, final Type type, final JsonDeserializationContext context,
                                   final CallbackInfoReturnable<CuboidFace> cir) {
        final JsonElement rules = json.getAsJsonObject().get(CustomBlockCulling.KEY);
        if (rules != null) {
            ((BedrockBlockFace) (Object) cir.getReturnValue()).viaFabricPlusBedrock$cullingRules(CustomBlockCulling.rules(GsonTrees.toViaVersion(rules)));
        }
        final JsonElement lighting = json.getAsJsonObject().get(CustomBlockLighting.KEY);
        if (lighting != null) {
            ((BedrockBlockFace) (Object) cir.getReturnValue()).viaFabricPlusBedrock$lighting(BlockLightingJson.fromJson(GsonTrees.toViaVersion(lighting).getAsJsonObject()));
        }
    }
}

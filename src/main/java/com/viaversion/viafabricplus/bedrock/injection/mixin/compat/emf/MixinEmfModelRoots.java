/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.emf;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerLayerModels;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "traben.entity_model_features.models.EMFModelHandler", remap = false)
public abstract class MixinEmfModelRoots {
    @WrapMethod(method = "injectIntoModelRootGetter")
    private ModelPart viaFabricPlusBedrock$retainLayerRoot(final ModelLayerLocation layer, final ModelPart root,
                                              final Operation<ModelPart> original) {
        return BedrockPlayerLayerModels.transformExternal(layer, () -> original.call(layer, root));
    }
}

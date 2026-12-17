/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.viaversion.viafabricplus.bedrock.render.BedrockModelTransforms;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ModelPart.class)
public abstract class MixinBedrockModelPartTransforms implements BedrockModelTransforms.Bound {
    @Unique private volatile Object viaFabricPlusBedrock$transformBinding;

    @Override
    public Object viaFabricPlusBedrock$transformBinding() {
        return this.viaFabricPlusBedrock$transformBinding;
    }

    @Override
    public void viaFabricPlusBedrock$transformBinding(final Object binding) {
        this.viaFabricPlusBedrock$transformBinding = binding;
    }

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V")
    private void nativeDrawing(final PoseStack poses, final VertexConsumer vertices, final int light,
                               final int overlay, final int color, final Operation<Void> original) {
        BedrockModelTransforms.visit((ModelPart) (Object) this, poses,
                () -> original.call(poses, vertices, light, overlay, color));
    }

    @WrapMethod(method = "visit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/model/geom/ModelPart$Visitor;)V")
    private void nativeBounds(final PoseStack poses, final ModelPart.Visitor visitor, final Operation<Void> original) {
        BedrockModelTransforms.visit((ModelPart) (Object) this, poses, () -> original.call(poses, visitor));
    }

    @WrapMethod(method = "translateAndRotate")
    private void nativeTransform(final PoseStack poses, final Operation<Void> original) {
        BedrockModelTransforms.transform((ModelPart) (Object) this, poses, () -> original.call(poses));
    }
}

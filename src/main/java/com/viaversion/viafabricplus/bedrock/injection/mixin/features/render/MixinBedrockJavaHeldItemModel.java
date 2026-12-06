/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.render.BedrockJavaHeldItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemModelResolver.class)
public abstract class MixinBedrockJavaHeldItemModel {
    @ModifyExpressionValue(method = "appendItemLayers", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;",
        ordinal = 0), require = 1)
    private Object javaModelForVanillaHeldItem(final Object model, @Local(argsOnly = true) final ItemStack stack,
                                               @Local(argsOnly = true) final ItemDisplayContext context) {
        if (!(model instanceof Identifier id) || !id.getNamespace().equals("viabedrock")) return model;
        return BedrockJavaHeldItemModel.select(id, BuiltInRegistries.ITEM.getKey(stack.getItem()),
            stack.getPrototype().get(DataComponents.ITEM_MODEL), context);
    }
}

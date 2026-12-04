/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryBlockIcon;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemShading;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Turns full block icon tops in GUI slots like native UI items; see {@link NativeInventoryBlockIcon}. */
@Mixin(CuboidItemModelWrapper.class)
public abstract class MixinNativeGuiBlockIcon {
    @WrapOperation(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setQuads(Lnet/minecraft/client/resources/model/geometry/ItemQuads;)V"))
    private void turnNativeTop(final ItemStackRenderState.LayerRenderState layer, final ItemQuads quads, final Operation<Void> original,
                               @Local(argsOnly = true) final ItemStack stack, @Local(argsOnly = true) final ItemDisplayContext context) {
        final var transform = ((ItemLayerRenderStateAccess) (Object) layer).stackanvil$itemTransform();
        original.call(layer, context == ItemDisplayContext.GUI && transform != null && NativeInventoryItemShading.active()
                ? NativeInventoryBlockIcon.quads(stack, transform.rotation(), quads) : quads);
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.creative;

import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.protocol.model.CreativeCatalog;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.item.CreativeModeTab$ItemDisplayBuilder")
public abstract class MixinCreativeModeTab_ItemDisplayBuilder {

    @Shadow
    @Final
    private CreativeModeTab tab;

    @Inject(method = "accept(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V",
        at = @At("HEAD"), cancellable = true)
    private void hideUnavailableBedrockItems(final CallbackInfo ci, @Local(argsOnly = true) final ItemStack stack) {
        if (this.tab.getType() != CreativeModeTab.Type.CATEGORY
            || !Identifier.DEFAULT_NAMESPACE.equals(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(this.tab).getNamespace())) {
            return;
        }
        final CreativeCatalog catalog = BedrockCreativeCatalog.current();
        if (catalog != null && !catalog.entries().isEmpty()
            && !BedrockCreativeCatalog.contains(stack.getItem(), catalog)) {
            ci.cancel();
        }
    }
}

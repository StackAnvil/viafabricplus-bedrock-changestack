/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.protocol.rewriter.ItemDataRewriter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CartographyTableMenu.class)
public abstract class MixinCartographyTableMenu {

    @Shadow @Final private Container container;
    @Shadow @Final private ResultContainer resultContainer;

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void preserveBedrockResult(final Container changed, final CallbackInfo ci) {
        if (this.viaFabricPlusBedrock$nativeItem(this.container.getItem(0))
                || this.viaFabricPlusBedrock$nativeItem(this.container.getItem(1))
                || this.viaFabricPlusBedrock$nativeItem(this.resultContainer.getItem(2))) {
            ci.cancel();
        }
    }

    @Unique
    private boolean viaFabricPlusBedrock$nativeItem(final ItemStack stack) {
        final var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getString(ItemDataRewriter.BEDROCK_IDENTIFIER_TAG)
                .filter(identifier -> !identifier.isEmpty()).isPresent();
    }

}

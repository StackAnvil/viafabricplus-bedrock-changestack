/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.api.model.NativeHandItemState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FirstPersonHandsAndItems.class)
public abstract class MixinBedrockHandItemLifecycle {
    @Shadow private ItemStack mainHandItem;
    @Shadow private ItemStack offHandItem;
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;

    @Shadow
    protected abstract boolean shouldInstantlyReplaceVisibleItem(ItemStack previous, ItemStack current, LocalPlayer player);

    @WrapMethod(method = "tick")
    private void tickNativeHands(final LocalPlayer player, final Operation<Void> original) {
        if (!BedrockPlayerSkins.hasNativeFirstPersonAppearance(player)) {
            original.call(player);
            return;
        }
        final ItemStack main = player.getMainHandItem();
        final ItemStack off = player.getOffhandItem();
        final var mainState = NativeHandItemState.advance(this.mainHandHeight, this.classifyJavaReplacement(this.mainHandItem, main, player));
        final var offState = NativeHandItemState.advance(this.offHandHeight, this.classifyJavaReplacement(this.offHandItem, off, player));
        this.oMainHandHeight = mainState.previousHeight();
        this.oOffHandHeight = offState.previousHeight();
        this.mainHandHeight = mainState.height();
        this.offHandHeight = offState.height();
        if (mainState.replaceItem()) {
            this.mainHandItem = main.copy();
        }
        if (offState.replaceItem()) {
            this.offHandItem = off.copy();
        }
    }

    @Unique
    private NativeHandItemState.Replacement classifyJavaReplacement(final ItemStack previous, final ItemStack current, final LocalPlayer player) {
        if (ItemStack.matches(previous, current)) {
            return NativeHandItemState.Replacement.RETAIN;
        }
        return this.shouldInstantlyReplaceVisibleItem(previous, current, player)
                ? NativeHandItemState.Replacement.UPDATE : NativeHandItemState.Replacement.ANIMATE;
    }
}

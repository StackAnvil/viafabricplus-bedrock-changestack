/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockGuiItemStyle;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemShading;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemStyle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiRenderer.class)
public abstract class MixinNativeGuiItemAtlas {
    @Shadow private int cachedGuiScale;
    @Unique private boolean nativeItems;

    /**
     * Native UI icons rasterize at the native UI scale and shade like native items, so the atlas uses that scale and
     * redraws its cached items when the Bedrock shading starts or stops.
     */
    @ModifyExpressionValue(method = "getGuiScaleInvalidatingItemAtlasIfChanged", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/state/WindowRenderState;guiScale:I"))
    private int nativeItemScale(final int javaScale) {
        final boolean active = NativeInventoryItemShading.active();
        if (active != this.nativeItems) {
            this.nativeItems = active;
            this.cachedGuiScale = -1;
        }
        return NativeInventoryItemShading.atlasScale(javaScale);
    }

    @WrapOperation(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addBlitToCurrentLayer(Lnet/minecraft/client/renderer/state/gui/BlitRenderState;)V"))
    private void styleItem(final GuiRenderState gui, final BlitRenderState blit, final Operation<Void> original,
                          @Local(argsOnly = true) final GuiItemRenderState item) {
        original.call(gui, NativeInventoryItemStyle.apply(blit, ((IBedrockGuiItemStyle) (Object) item).stackanvil$itemStyle()));
    }
}

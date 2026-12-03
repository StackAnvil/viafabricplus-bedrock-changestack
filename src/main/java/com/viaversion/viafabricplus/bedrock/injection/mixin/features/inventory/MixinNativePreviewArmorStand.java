/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.viaversion.viafabricplus.bedrock.screen.container.NativeEquipmentPreview;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArmorStandRenderer.class)
public abstract class MixinNativePreviewArmorStand {
    @Inject(method = "getRenderType(Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;",
            at = @At("HEAD"), cancellable = true)
    private void nativePreviewShading(final ArmorStandRenderState state, final boolean bodyVisible, final boolean translucent,
                                      final boolean glowing, final CallbackInfoReturnable<RenderType> cir) {
        final RenderType type = NativeEquipmentPreview.bodyRenderType(state, ((ArmorStandRenderer) (Object) this).getTextureLocation(state));
        if (type != null) cir.setReturnValue(type);
    }
}

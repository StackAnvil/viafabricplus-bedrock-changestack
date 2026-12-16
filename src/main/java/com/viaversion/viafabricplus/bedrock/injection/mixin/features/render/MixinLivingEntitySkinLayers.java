/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAttachables;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.LightCoordsUtil;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntitySkinLayers {
    @WrapOperation(
            method = "submit",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"))
    private void bedrockSkinLayer(
            final RenderLayer<EntityRenderState, ?> layer,
            final PoseStack poses,
            final SubmitNodeCollector collector,
            final int light,
            final EntityRenderState state,
            final float yaw,
            final float pitch,
            final Operation<Void> original) {
        int itemLight = light;
        if (state instanceof AvatarRenderState avatar) {
            if (layer instanceof HumanoidArmorLayer<?, ?, ?>
                    && ((BedrockPlayerAttachables.State) avatar).bedrockArmorHidden()) return;
            final var flags = BedrockPlayerSkins.options(avatar.skin).rendering();
            final boolean attachables = flags.getOrDefault("enable_attachables", true);
            if ((layer instanceof HumanoidArmorLayer<?, ?, ?> || layer instanceof WingsLayer<?, ?>)
                    && (!attachables || flags.getOrDefault("hide_armor", false))) return;
            if (layer instanceof ItemInHandLayer<?, ?>) {
                if (!attachables) return;
                if (flags.getOrDefault("held_item_ignores_lighting", false))
                    itemLight = LightCoordsUtil.FULL_BRIGHT;
            } else if (layer instanceof CustomHeadLayer<?, ?> && !attachables) return;
        }
        original.call(layer, poses, collector, itemLight, state, yaw, pitch);
    }
}

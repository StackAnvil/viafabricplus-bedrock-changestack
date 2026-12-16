/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockAvatarFrames;
import com.viaversion.viafabricplus.bedrock.render.BedrockEquippedAttachableLayer;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAnimationState;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAttachables;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class MixinAvatarAnimationRenderer extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
    protected MixinAvatarAnimationRenderer(final EntityRendererProvider.Context context,
                                          final PlayerModel model, final float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void equippedLayer(final CallbackInfo ci) {
        this.addLayer(new BedrockEquippedAttachableLayer((AvatarRenderer<?>) (Object) this));
    }

    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void animationPose(
            final Avatar entity,
            final AvatarRenderState state,
            final float partialTick,
            final CallbackInfo ci) {
        // Client skin mods can override getSkin() after this add-on. Restore the installed Bedrock skin by UUID
        // so the renderer, first-person hand and texture lookups all read the same identity.
        state.skin = BedrockPlayerSkins.skin(entity.getUUID(), state.skin);
        ((BedrockPlayerAttachables.State) state).bedrockArmorHidden(BedrockPlayerAttachables.armorHidden(entity));
        BedrockPlayerSkins.extractPitch(entity, state, partialTick);
        BedrockGuiActorContext.extracted(state);
        // The pose and every attachable read the same actor queries, so extract them once per avatar frame.
        final var queries = BedrockPlayerSkins.actorQueries(entity, state, partialTick);
        // World avatars sample together after extraction; avatars outside a world pass finish here.
        BedrockAvatarFrames.pose(entity.getUUID(), () -> BedrockPlayerSkins.preparePose(entity, state, partialTick, queries), pose -> {
            ((BedrockPlayerAnimationState) state).bedrockAnimationPose(pose);
            ((BedrockPlayerAnimationState) state).bedrockBodyVisibility(BedrockPlayerSkins.bodyVisibility(entity.getUUID()));
            ((BedrockPlayerAttachables.State) state).bedrockAttachables(BedrockPlayerAttachables.extract(entity, state, partialTick, queries));
        });
    }
}

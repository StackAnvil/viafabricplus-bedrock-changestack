/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public abstract class MixinBedrockDeathBlockOutline {
    /**
     * Native 1.26.60.5 draws no block outline for a dead player. Its death view of a player that died looking straight
     * down shows the floor block under the body without one, while Java keeps outlining the block the body looks at.
     */
    @Inject(method = "extractBlockOutline", at = @At("TAIL"))
    private void hideDeadPlayerOutline(final Camera camera, final LevelRenderState state, final CallbackInfo ci) {
        final var player = Minecraft.getInstance().player;
        if (BedrockInputPermissions.isBedrockConnection() && player != null && player.isDeadOrDying()) {
            state.blockOutlineRenderState = null;
        }
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockServerUiTextures;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Resolves shared converted UI images where every texture and UI lookup reads one namespace's packs. */
@Mixin(FallbackResourceManager.class)
public abstract class MixinServerUiTextureResources {
    @Shadow @Final private PackType type;
    @Unique private final BedrockServerUiTextures viafabricplusbedrock$uiTextures = new BedrockServerUiTextures();

    @Inject(method = "getResource", at = @At("RETURN"), cancellable = true)
    private void resolveSharedUiTexture(final Identifier id, final CallbackInfoReturnable<Optional<Resource>> cir) {
        if (this.type != PackType.CLIENT_RESOURCES) return;
        final Optional<Resource> found = cir.getReturnValue();
        final Optional<Resource> resolved = this.viafabricplusbedrock$uiTextures.lookup(id, found,
            ((FallbackResourceManager) (Object) this)::getResource);
        if (resolved != found) cir.setReturnValue(resolved);
    }
}

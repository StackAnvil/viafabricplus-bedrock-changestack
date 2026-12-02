/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPicking;
import com.viaversion.viafabricplus.bedrock.render.BedrockNameTagAnchors;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Entity;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Java shows a named actor's tag while the crosshair picks it, in the base renderer that the native actor renderer
 * inherits and again in the mob renderer. Native picking aims at the actor's interaction proxies, so the picked
 * proxy has to count as its actor, as the native producer (0x145397810) shows a tag the player looks at.
 */
@Mixin({EntityRenderer.class, MobRenderer.class})
public abstract class MixinBedrockPickedNameTag {
    @ModifyExpressionValue(method = {"shouldShowName(Lnet/minecraft/world/entity/Entity;D)Z", "shouldShowName(Lnet/minecraft/world/entity/Mob;D)Z"},
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;crosshairPickEntity:Lnet/minecraft/world/entity/Entity;"))
    private Entity pickedProxyOwner(final Entity picked) {
        if (!BedrockNameTagAnchors.enabled(ViaFabricPlus.api().targetVersion().equals(BedrockProtocolVersion.BEDROCK_LATEST))) return picked;
        return BedrockNameTagAnchors.lookedAt(picked, BedrockActorPicking::owner);
    }
}

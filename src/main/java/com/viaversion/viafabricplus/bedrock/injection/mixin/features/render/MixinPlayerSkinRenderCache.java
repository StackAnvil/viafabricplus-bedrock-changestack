/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inline player sprites and skulls use the same live native appearance as the tab list. */
@Mixin(PlayerSkinRenderCache.class)
public abstract class MixinPlayerSkinRenderCache {
    @Unique private final Map<ResolvableProfile, PlayerSkinRenderCache.RenderInfo> nativeHeads = new WeakHashMap<>();

    @WrapMethod(method = "createLookup")
    private Supplier<PlayerSkinRenderCache.RenderInfo> nativeLookup(final ResolvableProfile profile,
            final Operation<Supplier<PlayerSkinRenderCache.RenderInfo>> original) {
        final var fallback = original.call(profile);
        // Glyphs keep their supplier. Resolve again so later skin packets and resource reloads remain visible.
        return () -> this.nativeHead(profile, fallback.get());
    }

    @Inject(method = "getOrDefault", at = @At("RETURN"), cancellable = true)
    private void nativeDefault(final ResolvableProfile profile,
            final CallbackInfoReturnable<PlayerSkinRenderCache.RenderInfo> result) {
        result.setReturnValue(this.nativeHead(profile, result.getReturnValue()));
    }

    @Unique
    private PlayerSkinRenderCache.RenderInfo nativeHead(final ResolvableProfile profile,
                                                        final PlayerSkinRenderCache.RenderInfo fallback) {
        final var skin = BedrockPlayerSkins.headSkin(profile.partialProfile().id(), fallback.playerSkin());
        if (skin == fallback.playerSkin()) {
            this.nativeHeads.remove(profile);
            return fallback;
        }
        final var cached = this.nativeHeads.get(profile);
        if (cached != null && cached.playerSkin().equals(skin)) return cached;
        final var installed = ((PlayerSkinRenderCache) (Object) this).new RenderInfo(profile.partialProfile(), skin, profile.skinPatch());
        this.nativeHeads.put(profile, installed);
        return installed;
    }
}

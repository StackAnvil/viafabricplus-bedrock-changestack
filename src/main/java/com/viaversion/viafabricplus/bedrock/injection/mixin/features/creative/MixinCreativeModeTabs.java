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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.creative;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.item.BedrockCreativeTab;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.raphimc.viabedrock.protocol.model.CreativeCatalog;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeTabs.class)
public abstract class MixinCreativeModeTabs {

    @Shadow
    @Nullable
    private static CreativeModeTab.@Nullable ItemDisplayParameters CACHED_PARAMETERS;

    @Shadow
    private static void buildAllTabContents(final CreativeModeTab.ItemDisplayParameters parameters) {
    }

    @Unique
    private static CreativeCatalog viaFabricPlusBedrock$catalog;

    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void registerBedrockTab(final WritableRegistry<CreativeModeTab> registry, final CallbackInfo ci) {
        BedrockCreativeTab.register(registry);
    }

    @Inject(method = "tryRebuildTabContents", at = @At("HEAD"), cancellable = true)
    private static void rebuildForBedrockCatalog(final FeatureFlagSet enabledFeatures, final boolean hasPermissions,
                                                  final HolderLookup.Provider lookup, final CallbackInfoReturnable<Boolean> cir) {
        final CreativeCatalog catalog = BedrockCreativeCatalog.current();
        if (viaFabricPlusBedrock$catalog == catalog) {
            return;
        }
        viaFabricPlusBedrock$catalog = catalog;
        CACHED_PARAMETERS = new CreativeModeTab.ItemDisplayParameters(enabledFeatures, hasPermissions, lookup);
        buildAllTabContents(CACHED_PARAMETERS);
        cir.setReturnValue(true);
    }
}

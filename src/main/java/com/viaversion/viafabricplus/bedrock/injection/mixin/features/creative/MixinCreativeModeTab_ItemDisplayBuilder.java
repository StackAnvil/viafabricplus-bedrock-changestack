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

import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BedrockCreativeTab;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.model.CreativeCatalog;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

@Mixin(targets = "net.minecraft.world.item.CreativeModeTab$ItemDisplayBuilder")
public abstract class MixinCreativeModeTab_ItemDisplayBuilder {

    @Shadow
    @Final
    private CreativeModeTab tab;

    @Unique
    private final Set<Integer> viaFabricPlusBedrock$inserted = new HashSet<>();

    @Unique
    private boolean viaFabricPlusBedrock$inserting;

    @Inject(method = "accept(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V",
        at = @At("HEAD"), cancellable = true)
    private void useServerCreativeItems(final ItemStack stack, @Coerce final Object visibility,
                                        final CallbackInfo ci) {
        if (this.viaFabricPlusBedrock$inserting || this.tab.getType() != CreativeModeTab.Type.CATEGORY
            || !Identifier.DEFAULT_NAMESPACE.equals(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(this.tab).getNamespace())) {
            return;
        }
        final CreativeCatalog catalog = BedrockCreativeCatalog.current();
        if (catalog == null || catalog.entries().isEmpty()) {
            return;
        }
        ci.cancel();
        final String identifier = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        final Integer javaId = BedrockProtocol.MAPPINGS.getJavaItems().get(identifier);
        if (javaId == null) {
            return;
        }
        this.viaFabricPlusBedrock$inserting = true;
        try {
            for (final CreativeCatalog.Entry entry : BedrockCreativeCatalog.entriesForDisplay(catalog, javaId)) {
                if (this.viaFabricPlusBedrock$inserted.add(entry.netId())) {
                    BedrockCreativeTab.accept(this, BedrockCreativeCatalog.toNative(entry), visibility);
                }
            }
        } finally {
            this.viaFabricPlusBedrock$inserting = false;
        }
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Optional host integrations require their owning mod as well as their target classes. */
public final class BedrockMixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        if (mixinClassName.startsWith("com.viaversion.viafabricplus.bedrock.injection.mixin.compat.moreculling.")) {
            return FabricLoader.getInstance().isModLoaded("moreculling");
        }
        if (mixinClassName.startsWith("com.viaversion.viafabricplus.bedrock.injection.mixin.compat.emf.")) {
            return FabricLoader.getInstance().isModLoaded("entity_model_features");
        }
        return !mixinClassName.startsWith("com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris.")
                || FabricLoader.getInstance().isModLoaded("iris");
    }

    @Override public void onLoad(final String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {}
    @Override public void postApply(final String targetClassName, final ClassNode targetClass, final String mixinClassName, final IMixinInfo mixinInfo) {}
}

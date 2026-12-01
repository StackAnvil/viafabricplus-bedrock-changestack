/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Retires HUD font and image caches on the resource reload's client apply executor. */
public final class NativeHudResources extends SimplePreparableReloadListener<Boolean> {
    @Override
    protected Boolean prepare(final ResourceManager resources, final ProfilerFiller profiler) { return true; }

    @Override
    protected void apply(final Boolean prepared, final ResourceManager resources, final ProfilerFiller profiler) {
        BedrockHudOverlays.resourcesReloaded();
        NativeUiImages.clearPackCache();
    }
}

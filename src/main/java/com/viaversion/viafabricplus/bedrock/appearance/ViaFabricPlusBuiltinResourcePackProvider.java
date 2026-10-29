/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viaversion.api.connection.UserConnection;
import net.raphimc.viabedrock.api.resourcepack.ResourcePack;
import net.raphimc.viabedrock.api.resourcepack.BaseGameVersion;
import net.raphimc.viabedrock.protocol.provider.BuiltinResourcePackProvider;

import java.io.IOException;
import java.util.List;

/** Supplies bundled native visual and actor resources on ViaBedrock's resource-pack worker. */
public final class ViaFabricPlusBuiltinResourcePackProvider extends BuiltinResourcePackProvider {
    private final LibraryLoader library;

    public ViaFabricPlusBuiltinResourcePackProvider() {
        this(() -> BedrockBuiltinAssets.load().library());
    }

    ViaFabricPlusBuiltinResourcePackProvider(final LibraryLoader library) {
        this.library = library;
    }

    @Override
    public List<ResourcePack> load(final UserConnection user, final BaseGameVersion version) throws IOException {
        return this.library.load().forVersion(version).resourcePacks();
    }

    @FunctionalInterface
    interface LibraryLoader {
        BedrockResourceLibrary load() throws IOException;
    }
}

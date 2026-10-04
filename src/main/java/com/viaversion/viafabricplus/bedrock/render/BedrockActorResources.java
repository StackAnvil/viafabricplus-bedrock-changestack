/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackSource;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;

import java.io.IOException;

/** Accepted native actor assets use the same resource-manager lifetime on direct and proxy connections. */
public final class BedrockActorResources {

    private static boolean loaded;
    private static ResourcePackStorage packs;

    private BedrockActorResources() {
    }

    /** Called on the Minecraft thread. Reading accepted assets never initiates account sign-in. */
    public static ResourcePackStorage get() {
        if (loaded) return packs;
        loaded = true;
        final var resources = Minecraft.getInstance().getResourceManager();
        final var stack = resources.getResourceStack(Identifier.fromNamespaceAndPath("viabedrock", "actor_library.bin"));
        for (int index = stack.size() - 1; index >= 0; index--) {
            final var resource = stack.get(index);
            if (resource.source().location().source() != PackSource.SERVER) continue;
            try (var input = resource.open()) {
                packs = ResourcePackStorage.nativeActors(NativeActorLibrary.decode(input));
            } catch (IOException | RuntimeException invalid) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not read accepted native actor resources", invalid);
            }
            break;
        }
        return packs;
    }

    public static void clear() {
        loaded = false;
        packs = null;
    }

}

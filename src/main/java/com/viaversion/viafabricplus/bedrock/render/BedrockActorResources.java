/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockEquipmentResources;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Util;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/** Accepted native actor assets use the same resource-manager lifetime on direct and proxy connections. */
public final class BedrockActorResources {

    private static boolean loaded;
    private static ResourcePackStorage packs;
    private static CompletableFuture<ResourcePackStorage> preparing;

    private BedrockActorResources() {
    }

    /**
     * Called on the Minecraft thread when resources reload. Starts reading the accepted assets on a worker. The first
     * actor packet after a join otherwise decoded the archive and parsed its definitions on the render thread, inside
     * the longest frame of the join.
     */
    public static void prepare(final ResourceManager resources) {
        clear();
        preparing = CompletableFuture.supplyAsync(() -> {
            final ResourcePackStorage accepted = read(resources);
            if (accepted != null) {
                try {
                    BedrockActorAnimation.prepareServerEntities(accepted);
                } catch (IOException | RuntimeException invalid) {
                    ViaFabricPlusBedrock.impl().logger().warn("Could not prepare server entity animations", invalid);
                }
            }
            return accepted;
        }, Util.backgroundExecutor());
    }

    /** Called on the Minecraft thread. Reading accepted assets never initiates account sign-in. */
    public static ResourcePackStorage get() {
        if (loaded) return packs;
        loaded = true;
        final var pending = preparing;
        preparing = null;
        packs = pending != null ? pending.join() : read(Minecraft.getInstance().getResourceManager());
        return packs;
    }

    private static ResourcePackStorage read(final ResourceManager resources) {
        try {
            final var archive = BedrockAcceptedResources.archive(resources);
            if (archive.isPresent()) return ResourcePackStorage.nativeActors(archive.get().layers(), archive.get().version());
        } catch (IOException | RuntimeException invalid) {
            ViaFabricPlusBedrock.impl().logger().warn("Could not read accepted native actor resources", invalid);
        }
        return null;
    }

    public static void clear() {
        BedrockActorOcclusion.clear();
        BedrockEquipmentResources.clear();
        com.viaversion.viafabricplus.bedrock.appearance.BedrockEntityResources.clear();
        BedrockShaderEmission.clear();
        BedrockAcceptedResources.clear();
        loaded = false;
        packs = null;
        // A read still running would cache the archive it decoded after this clear, so let it finish first.
        final var pending = preparing;
        preparing = null;
        if (pending != null) {
            pending.join();
            BedrockAcceptedResources.clear();
        }
    }

}

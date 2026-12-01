/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.resourcepack;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viaversion.api.connection.UserConnection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider;

/** Applies the download setting, or shows the Bedrock dialog when the player should choose. */
public final class ViaFabricPlusResourcePackDownloadProvider extends ResourcePackDownloadProvider {

    @Override
    public CompletableFuture<Choice> choose(final UserConnection user, final Offer offer) {
        final Choice automatic = ViaFabricPlusBedrock.impl().settings().resourcePackDownloads().value().choice();
        if (automatic != null) {
            return CompletableFuture.completedFuture(automatic);
        }
        final CompletableFuture<Choice> choice = new CompletableFuture<>();
        Minecraft.getInstance().execute(() -> BedrockResourcePackPromptScreen.open(offer, choice));
        return choice.thenApply(chosen -> {
            if (chosen == Choice.LEAVE) {
                // Java disconnects with this reason when the player declines a required server pack.
                final Connection connection = user.getChannel().pipeline().get(Connection.class);
                if (connection != null) {
                    connection.disconnect(Component.translatable("multiplayer.requiredTexturePrompt.disconnect"));
                }
            }
            return chosen;
        });
    }
}

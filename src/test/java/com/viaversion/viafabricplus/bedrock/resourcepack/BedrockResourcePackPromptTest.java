/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.resourcepack;

import java.util.List;
import java.util.UUID;
import net.raphimc.viabedrock.api.resourcepack.ResourcePack;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider.Choice;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider.Offer;
import net.raphimc.viabedrock.protocol.provider.ResourcePackDownloadProvider.Pack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockResourcePackPromptTest {

    private static final Pack ADD_ON = new Pack(new ResourcePack.Key(UUID.randomUUID(), "1.0.0"), 1, true);
    private static final Pack TEXTURES = new Pack(new ResourcePack.Key(UUID.randomUUID(), "1.0.0"), 1, false);

    @Test
    void onlyOptionalPacksCanBeSkippedWhileJoining() {
        assertEquals(List.of(Choice.DOWNLOAD_ALL, Choice.DOWNLOAD_NONE),
                BedrockResourcePackPrompt.of(new Offer(false, List.of(TEXTURES))).buttons());
        assertEquals(List.of(Choice.DOWNLOAD_ALL, Choice.DOWNLOAD_REQUIRED, Choice.LEAVE),
                BedrockResourcePackPrompt.of(new Offer(false, List.of(ADD_ON, TEXTURES))).buttons());
        assertEquals(List.of(Choice.DOWNLOAD_REQUIRED, Choice.LEAVE),
                BedrockResourcePackPrompt.of(new Offer(false, List.of(ADD_ON))).buttons());
        assertEquals(List.of(Choice.DOWNLOAD_ALL, Choice.LEAVE),
                BedrockResourcePackPrompt.of(new Offer(true, List.of(TEXTURES))).buttons());
    }
}

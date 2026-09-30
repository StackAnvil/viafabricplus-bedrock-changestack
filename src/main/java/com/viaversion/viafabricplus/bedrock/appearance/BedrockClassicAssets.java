/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;

import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Resolves classic pack dependencies from the licensed game package when needed. */
public final class BedrockClassicAssets {
    private BedrockClassicAssets() {}

    public static CompletableFuture<BedrockClassicSkinPack> load(
            final Path path, final BedrockAuthManager account) {
        return CompletableFuture.supplyAsync(
                () -> {
                    final BedrockClassicModel.ModelSource source =
                            new BedrockClassicModel.ModelSource() {
                                private BedrockBuiltinAssets.Contents library;

                                @Override
                                public JsonObject find(final String identifier) throws IOException {
                                    try {
                                        if (this.library == null)
                                            this.library = BedrockBuiltinAssets.load(account);
                                        return this.library.model(identifier);
                                    } catch (IOException e) {
                                        throw e;
                                    } catch (Exception e) {
                                        throw new IOException(
                                                "Could not load the built-in model library", e);
                                    }
                                }
                            };
                    try {
                        return BedrockClassicSkinPack.read(path, source);
                    } catch (IOException e) {
                        throw new CompletionException(e);
                    }
                });
    }
}

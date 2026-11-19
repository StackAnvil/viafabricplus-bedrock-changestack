/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;


import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import java.util.concurrent.CompletionException;

/** Resolves classic pack dependencies from the licensed game package when needed. */
public final class BedrockClassicAssets {
    private BedrockClassicAssets() {}

    public static CompletableFuture<BedrockClassicSkinPack> load(
            final Path path) {
        return load(source -> BedrockClassicSkinPack.read(path, source));
    }

    /** The game's built-in Standard pack with Steve, Alex and the other starter skins. No account owns it. */
    static final String STANDARD_PACK = "c18e65aa-7b21-4637-9b63-8ad63622ef01";

    /** Reads the bundled copy of the Standard pack, which uses the native pack's identity and skin order. */
    static CompletableFuture<BedrockClassicSkinPack> loadStandard() {
        return load(source -> {
            final Map<String, byte[]> files = new HashMap<>();
            try (InputStream input = BedrockProtocol.class.getResourceAsStream("/assets/viabedrock/skin_packs/vanilla.mcpack")) {
                if (input == null) throw new IOException("The bundled Standard skin pack is missing");
                try (ZipInputStream zip = new ZipInputStream(input)) {
                    for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                        if (!entry.isDirectory()) files.put(entry.getName(), zip.readAllBytes());
                    }
                }
            }
            return BedrockClassicSkinPack.readAccountPack("Standard", files, source);
        });
    }

    static CompletableFuture<BedrockClassicSkinPack> loadAccount(
            final String name, final Map<String, byte[]> files) {
        return load(source -> BedrockClassicSkinPack.readAccountPack(name, files, source));
    }

    private static CompletableFuture<BedrockClassicSkinPack> load(
            final PackReader reader) {
        return CompletableFuture.supplyAsync(
                () -> {
                    final BedrockClassicModel.ModelSource source =
                            new BedrockClassicModel.ModelSource() {
                                private BedrockBuiltinAssets.Contents library;

                                @Override
                                public JsonObject find(final String identifier) throws IOException {
                                    if (this.library == null)
                                        this.library = BedrockBuiltinAssets.load();
                                    return this.library.model(identifier);
                                }
                            };
                    try {
                        final BedrockClassicSkinPack pack = reader.read(source);
                        for (final var skin : pack.skins())
                            if (!skin.options().animations().isEmpty())
                                BedrockActorAnimation.read(
                                        BedrockBuiltinAssets.load().library(),
                                        skin.options());
                        return pack;
                    } catch (Exception e) {
                        throw new CompletionException(e);
                    }
                });
    }

    @FunctionalInterface
    private interface PackReader {
        BedrockClassicSkinPack read(BedrockClassicModel.ModelSource source) throws IOException;
    }

    public static CompletableFuture<BedrockActorAnimation> animations(
            final BedrockClassicOptions options) {
        return CompletableFuture.supplyAsync(
                () -> {
                    try {
                        return BedrockActorAnimation.read(
                                BedrockBuiltinAssets.load().library(), options);
                    } catch (Exception e) {
                        throw new CompletionException(e);
                    }
                });
    }
}

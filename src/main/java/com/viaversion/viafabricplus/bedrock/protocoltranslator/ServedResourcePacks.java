/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.protocoltranslator;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.raphimc.viabedrock.ViaBedrock;
import net.raphimc.viabedrock.api.resourcepack.http.ConvertedResourcePackCache;
import net.raphimc.viabedrock.api.resourcepack.http.ResourcePackHttpServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

/**
 * Hands the client the packs that ViaBedrock serves in this process through Java's pack download cache.
 * The client then finds a file with the requested hash and makes no loopback HTTP request, which mods
 * such as ExploitPreventer block as a connection to a local address.
 */
public final class ServedResourcePacks {

    private static final Logger LOGGER = LogManager.getLogger("ViaFabricPlus Bedrock");

    private ServedResourcePacks() {
    }

    /** Writes the pack served at {@code url} to the file that HttpUtil.downloadFile checks before it connects. */
    public static void cache(final Path targetDir, final URL url, final @Nullable String requestedHash) {
        final ResourcePackHttpServer server = ViaBedrock.getResourcePackServer();
        if (requestedHash == null || server == null) {
            return;
        }
        final ConvertedResourcePackCache.Pack pack = server.getServedPack(url.toString());
        if (pack == null) {
            return;
        }
        try {
            cache(targetDir, requestedHash, pack);
        } catch (final IOException e) {
            // The client still falls back to the HTTP download.
            LOGGER.warn("Could not cache the served resource pack {}", pack.id(), e);
        }
    }

    static void cache(final Path targetDir, final String requestedHash, final ConvertedResourcePackCache.Pack pack) throws IOException {
        if (!pack.sha1().equalsIgnoreCase(requestedHash)) {
            return;
        }
        // HttpUtil.cachedFilePath names the file after the requested hash and verifies its content.
        final Path target = targetDir.resolve(requestedHash);
        if (Files.isRegularFile(target) && Files.size(target) == pack.size()) {
            return;
        }
        Files.createDirectories(targetDir);
        final Path temporary = Files.createTempFile(targetDir, "viabedrock", ".tmp");
        try {
            if (pack.bytes() != null) {
                Files.write(temporary, pack.bytes());
            } else {
                Files.copy(pack.path(), temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

}

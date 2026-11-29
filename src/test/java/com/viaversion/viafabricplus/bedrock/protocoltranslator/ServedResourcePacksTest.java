/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.protocoltranslator;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import java.io.IOException;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.util.HttpUtil;
import net.raphimc.viabedrock.api.resourcepack.http.ConvertedResourcePackCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ServedResourcePacksTest {

    private static final byte[] CONTENT = "converted pack".getBytes(StandardCharsets.UTF_8);
    private static final HashCode HASH = Hashing.sha1().hashBytes(CONTENT);

    @Test
    void javaDownloadUsesTheCachedPackWithoutConnecting(@TempDir final Path directory) throws IOException {
        final Path packFile = directory.resolve("pack.zip");
        Files.write(packFile, CONTENT);
        final Path downloads = directory.resolve("downloads");

        ServedResourcePacks.cache(downloads, HASH.toString(), pack(packFile, null));

        final Path downloaded = HttpUtil.downloadFile(downloads, closedPortUrl(), Map.of(), Hashing.sha1(), HASH,
                Integer.MAX_VALUE, Proxy.NO_PROXY, new IgnoredProgress());
        assertArrayEquals(CONTENT, Files.readAllBytes(downloaded));
    }

    @Test
    void packWithAnotherHashIsNotCached(@TempDir final Path directory) throws IOException {
        final HashCode otherHash = Hashing.sha1().hashBytes(new byte[]{1});

        ServedResourcePacks.cache(directory, otherHash.toString(), pack(null, CONTENT));

        assertFalse(Files.exists(directory.resolve(otherHash.toString())));
    }

    private static ConvertedResourcePackCache.Pack pack(final Path path, final byte[] bytes) {
        return new ConvertedResourcePackCache.Pack(path, bytes, CONTENT.length, HASH.toString(), UUID.randomUUID(), Map.of());
    }

    /** A URL that refuses connections, so the download succeeds only from the cache. */
    private static URL closedPortUrl() throws IOException {
        final int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        return URI.create("http://127.0.0.1:" + port + "/?token=" + UUID.randomUUID()).toURL();
    }

    private static final class IgnoredProgress implements HttpUtil.DownloadProgressListener {
        @Override
        public void requestStart() {
        }

        @Override
        public void downloadStart(final OptionalLong sizeBytes) {
        }

        @Override
        public void downloadedBytes(final long bytesSoFar) {
        }

        @Override
        public void requestFinished(final boolean success) {
        }
    }

}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.appearance;

import net.pistonmaster.stackanvil.assets.BedrockAssets;

import net.pistonmaster.stackanvil.persona.PersonaPack;
import java.awt.image.BufferedImage;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipInputStream;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Acquires and decodes licensed Marketplace content using the selected account. */
final class BedrockMarketplaceAssets {
    private static final URI INVENTORY =
            URI.create(
                    "https://entitlements.mktpl.minecraft-services.net/api/v1.0/player/inventory?includeReceipt=true");
    private static final URI CATALOG =
            URI.create("https://20ca2.playfabapi.com/Catalog/GetPublishedItem");
    private static final int MAX_JSON_BYTES = 2 * 1024 * 1024;
    private static final int MAX_PACK_BYTES = 32 * 1024 * 1024;
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private BedrockMarketplaceAssets() {}

    static Map<String, byte[]> accountKeys(final BedrockAuthManager account) throws Exception {
        final JsonObject inventory =
                json(
                        request(
                                HttpRequest.newBuilder(INVENTORY)
                                        .header(
                                                "Authorization",
                                                account.getMinecraftSession()
                                                        .getUpToDate()
                                                        .getAuthorizationHeader())
                                        .header("Accept", "application/json")
                                        .GET(),
                                MAX_JSON_BYTES));
        return receiptKeys(
                json(
                        Base64.getDecoder()
                                .decode(
                                        inventory
                                                .getAsJsonObject("result")
                                                .get("receipt")
                                                .getAsString())));
    }

    static JsonObject published(final BedrockAuthManager account, final String product)
            throws Exception {
        final JsonObject body = new JsonObject();
        body.addProperty("ItemId", UUID.fromString(product).toString());
        final JsonObject response =
                json(
                        request(
                                HttpRequest.newBuilder(CATALOG)
                                        .header(
                                                "X-EntityToken",
                                                account.getPlayFabToken()
                                                        .getUpToDate()
                                                        .getEntityToken()
                                                        .getToken())
                                        .header("Content-Type", "application/json")
                                        .POST(HttpRequest.BodyPublishers.ofString(body.toString())),
                                MAX_JSON_BYTES));
        return response.getAsJsonObject("data").getAsJsonObject("Item");
    }

    static JsonObject searchPack(final BedrockAuthManager account, final UUID pack)
            throws Exception {
        final JsonObject body = new JsonObject();
        body.addProperty("Top", 2);
        body.addProperty(
                "Filter", "tags/any(t:t eq '" + pack + "') and contentType eq 'PersonaDurable'");
        // The target catalog search is visible through the master player token. The title-player
        // token used by GetPublishedItem returns an empty search, even for an existing product.
        return json(
                request(
                        HttpRequest.newBuilder(CATALOG.resolve("Search"))
                                .header(
                                        "X-EntityToken",
                                        account.getPlayFabMasterToken().getUpToDate().getToken())
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(body.toString())),
                        MAX_JSON_BYTES));
    }

    static byte[] download(final JsonObject item, final String type) throws Exception {
        URI download = null;
        for (final var element : item.getAsJsonArray("Contents")) {
            final var content = element.getAsJsonObject();
            if (type.equals(content.get("Type").getAsString())) {
                download = URI.create(content.get("Url").getAsString());
                break;
            }
        }
        validateDownload(download);
        return request(
                HttpRequest.newBuilder(download)
                        .header("User-Agent", "libhttpclient/1.0.0.0")
                        .header("Accept", "*/*")
                        .GET(),
                MAX_PACK_BYTES);
    }

    static void validateDownload(final URI download) throws IOException {
        if (download == null
                || !"https".equalsIgnoreCase(download.getScheme())
                || download.getUserInfo() != null
                || download.getFragment() != null
                || (download.getPort() != -1 && download.getPort() != 443)
                || download.getHost() == null) {
            throw new IOException("The Marketplace catalog returned an invalid asset location");
        }
        final String host = download.getHost().toLowerCase(Locale.ROOT);
        if (!host.matches("xforgeassets[0-9]+\\.xboxlive\\.com")
                && !host.matches("content[0-9]+\\.prod\\.catalog\\.playfab\\.com")) {
            throw new IOException("The Marketplace catalog returned an invalid asset location");
        }
    }

    static Map<String, byte[]> receiptKeys(final JsonObject receipt) throws IOException {
        try {
            final byte[] entity =
                    receipt.get("EntityId").getAsString().getBytes(StandardCharsets.UTF_8);
            final byte[] device =
                    receipt.getAsJsonObject("ReceiptData")
                            .get("DeviceId")
                            .getAsString()
                            .getBytes(StandardCharsets.UTF_8);
            if (entity.length < 32 || device.length < 32)
                throw new IOException("The entitlement receipt has an invalid identity");
            final Map<String, byte[]> keys = new LinkedHashMap<>();
            for (final var element : receipt.getAsJsonArray("EntitlementReceipts")) {
                final JsonObject entry = element.getAsJsonObject();
                if (!entry.has("ContentKey")
                        || entry.get("ContentKey").isJsonNull()
                        || entry.get("ContentKey").getAsString().isEmpty()) continue;
                final byte[] encoded =
                        Base64.getDecoder().decode(entry.get("ContentKey").getAsString());
                if (encoded.length != 64)
                    throw new IOException("The entitlement receipt has an invalid content key");
                final byte[] key = new byte[32];
                for (int index = 0; index < key.length; index++)
                    key[index] = (byte) (entity[index] ^ device[index] ^ encoded[index * 2]);
                keys.put(UUID.fromString(entry.get("PackId").getAsString()).toString(), key);
            }
            return keys;
        } catch (RuntimeException e) {
            throw new IOException("The entitlement receipt is invalid", e);
        }
    }

    static Pack decode(
            final byte[] source, final String expectedPack, final Collection<byte[]> keys)
            throws IOException {
        try {
            Map<String, byte[]> files = unzip(source);
            if (files.size() == 1) {
                final var wrapper = files.entrySet().iterator().next();
                if (wrapper.getKey().endsWith(".zip")) files = unzip(wrapper.getValue());
            }
            final JsonObject manifest = json(required(files, "manifest.json"));
            if (!expectedPack.equals(
                    manifest.getAsJsonObject("header").get("uuid").getAsString())) {
                throw new IOException("The downloaded Marketplace pack has a different identity");
            }
            final byte[] contents = required(files, "contents.json");
            if (contents.length < 256
                    || contents[4] != (byte) 0xFC
                    || contents[5] != (byte) 0xB9
                    || contents[6] != (byte) 0xCF
                    || contents[7] != (byte) 0x9B
                    || (contents[16] & 0xFF) != expectedPack.length()
                    || !expectedPack.equals(
                            new String(
                                    contents, 17, expectedPack.length(), StandardCharsets.UTF_8))) {
                throw new IOException(
                        "The downloaded Marketplace pack has an invalid content index");
            }
            final byte[] encryptedIndex = Arrays.copyOfRange(contents, 256, contents.length);
            JsonObject index = null;
            final List<byte[]> attempted = new ArrayList<>();
            for (final byte[] key : keys) {
                if (attempted.stream().anyMatch(previous -> Arrays.equals(previous, key))) continue;
                attempted.add(key);
                try {
                    final JsonObject candidate = json(decrypt(encryptedIndex, key));
                    if (candidate.has("content") && candidate.get("content").isJsonArray()) {
                        index = candidate;
                        break;
                    }
                } catch (IOException | GeneralSecurityException e) {
                    // A free Marketplace pack can share a key with a different receipt entry.
                    // Try the remaining account keys without retaining or logging them.
                }
            }
            if (index == null)
                throw new IOException("No account receipt key decodes this Marketplace pack");
            final Map<String, byte[]> decoded = new LinkedHashMap<>();
            for (final var element : index.getAsJsonArray("content")) {
                final JsonObject entry = element.getAsJsonObject();
                final String path = entry.get("path").getAsString();
                if (path.endsWith("/")) continue;
                final byte[] data = required(files, path);
                decoded.put(
                        path,
                        entry.has("key")
                                        && !entry.get("key").isJsonNull()
                                        && !entry.get("key").getAsString().isEmpty()
                                ? decrypt(
                                        data,
                                        entry.get("key")
                                                .getAsString()
                                                .getBytes(StandardCharsets.ISO_8859_1))
                                : data);
            }
            decoded.put("manifest.json", files.get("manifest.json"));
            return new Pack(expectedPack, Map.copyOf(decoded));
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new IOException("The Marketplace pack could not be decoded", e);
        }
    }

    private static byte[] decrypt(final byte[] data, final byte[] key)
            throws GeneralSecurityException {
        if (key.length != 32) throw new GeneralSecurityException("Invalid content key length");
        final Cipher cipher = Cipher.getInstance("AES/CFB8/NoPadding");
        cipher.init(
                Cipher.DECRYPT_MODE,
                new SecretKeySpec(key, "AES"),
                new IvParameterSpec(Arrays.copyOf(key, 16)));
        return cipher.doFinal(data);
    }

    private static Map<String, byte[]> unzip(final byte[] source) throws IOException {
        if (source.length > MAX_PACK_BYTES)
            throw new IOException("The Marketplace archive is too large");
        final Map<String, byte[]> files = new LinkedHashMap<>();
        int total = 0;
        try (final ZipInputStream input = new ZipInputStream(new ByteArrayInputStream(source))) {
            for (var entry = input.getNextEntry(); entry != null; entry = input.getNextEntry()) {
                if (entry.isDirectory()) continue;
                final String path = entry.getName();
                if (files.size() >= 1024
                        || path.startsWith("/")
                        || path.contains("\\")
                        || Arrays.asList(path.split("/")).contains(".."))
                    throw new IOException("The Marketplace archive has an invalid path");
                final byte[] data = limited(input, MAX_PACK_BYTES - total);
                total += data.length;
                // Native archives contain an obsolete contents.json before their final encrypted
                // index.
                if (files.put(path, data) != null && !"contents.json".equals(path)) {
                    throw new IOException("The Marketplace archive has duplicate entries");
                }
            }
        }
        if (files.isEmpty()) throw new IOException("The Marketplace archive is empty");
        return files;
    }

    private static byte[] required(final Map<String, byte[]> files, final String path)
            throws IOException {
        final byte[] value = files.get(path);
        if (value == null)
            throw new IOException("The Marketplace archive is missing an indexed file");
        return value;
    }

    static byte[] request(final HttpRequest.Builder builder, final int limit)
            throws IOException, InterruptedException {
        final var response =
                HTTP.send(
                        builder.timeout(Duration.ofSeconds(30)).build(),
                        HttpResponse.BodyHandlers.ofInputStream());
        try (final InputStream input = response.body()) {
            if (response.statusCode() / 100 != 2)
                throw new IOException(
                        "The Marketplace asset request failed: HTTP " + response.statusCode());
            return limited(input, limit);
        }
    }

    private static byte[] limited(final InputStream input, final int limit) throws IOException {
        final byte[] data = input.readNBytes(limit + 1);
        if (data.length > limit)
            throw new IOException("The Marketplace asset exceeds the size limit");
        return data;
    }

    private static JsonObject json(final byte[] bytes) throws IOException {
        if (bytes.length > MAX_JSON_BYTES)
            throw new IOException("The Marketplace metadata is too large");
        try {
            return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("The Marketplace metadata is invalid", e);
        }
    }

    record Pack(String id, Map<String, byte[]> files) implements PersonaPack {
        @Override
        public int order(final String type) throws IOException {
            return BedrockPersonaSources.order(type);
        }

        @Override
        public BufferedImage image(final String path) throws IOException {
            BedrockAssets.validPath(path);
            return BedrockPersonaAnimations.image(files.get(path));
        }

        @Override
        public BufferedImage mask(final String path) throws IOException {
            BedrockAssets.validPath(path);
            return BedrockPersonaSources.tga(files.get(path));
        }
    }
}

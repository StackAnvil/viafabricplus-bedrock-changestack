/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntUnaryOperator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.ProtocolConstants;

/** Loads the versioned built-in resource libraries shipped with the add-on. */
final class BedrockBuiltinAssets {
    static final int MAX_FILE_BYTES = 32 * 1024 * 1024;
    static final int MAX_TOTAL_BYTES = 256 * 1024 * 1024;
    private static final int MAX_ARCHIVE_BYTES = 64 * 1024 * 1024;
    private static final int MAX_LOGICAL_FILES = 32768;
    private static final String PACK_ID = "2099de18-429a-465a-a49b-fc4710a17bb3";
    private static final String ROOT = "/assets/viafabricplus-bedrock/builtin/";
    /** ViaBedrock's image bundle, which a shared library reads instead of repeating its textures. */
    static final String CORE_IMAGES = "/assets/viabedrock/builtin_images.zip";
    private static Contents bundled;

    private BedrockBuiltinAssets() {}

    static synchronized Contents load() throws IOException {
        if (bundled == null) {
            final JsonObject manifest;
            try (InputStream input = openResource("manifest.json")) {
                manifest = json(input.readNBytes(8 * 1024 * 1024 + 1));
            }
            final Map<String, byte[]> files = readFiles(manifest, ProtocolConstants.BEDROCK_VERSION_NAME,
                    BedrockBuiltinAssets::openResource);
            final String version = manifest.get("version").getAsString();
            final Contents contents = index(version, files);
            requireLibrary(files, version, contents.library());
            bundled = contents;
        }
        return bundled;
    }

    static Map<String, byte[]> readFiles(final JsonObject manifest, final String protocolVersion,
            final ResourceOpener resources) throws IOException {
        try {
            final String version = manifest.get("version").getAsString();
            if (manifest.get("format").getAsInt() != 1
                    || !protocolVersion.equals(manifest.get("protocolVersion").getAsString())
                    || !version.matches("[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+")
                    || !version.startsWith(protocolVersion + ".")) {
                throw new IOException("Bundled Bedrock assets do not match the target version");
            }
            final int expectedFiles = manifest.get("files").getAsInt();
            final long expectedBytes = manifest.get("expandedBytes").getAsLong();
            final var archives = manifest.getAsJsonArray("archives");
            if (expectedFiles < 1 || expectedFiles > MAX_LOGICAL_FILES
                    || expectedBytes < 0 || expectedBytes > MAX_TOTAL_BYTES
                    || archives.isEmpty() || archives.size() > 16) {
                throw new IOException("Invalid bundled Bedrock asset limits");
            }
            final Map<String, byte[]> files = new LinkedHashMap<>();
            final java.util.Set<String> names = new java.util.HashSet<>();
            long total = 0;
            for (final var element : archives) {
                final JsonObject archive = element.getAsJsonObject();
                final String name = archive.get("name").getAsString();
                if (!name.matches("builtin-[0-9]{2}\\.zip") || !names.add(name)) {
                    throw new IOException("Invalid bundled Bedrock archive name");
                }
                final byte[] bytes;
                try (InputStream input = resources.open(name)) {
                    if (input == null) throw new IOException("Missing bundled Bedrock archive: " + name);
                    bytes = input.readNBytes(MAX_ARCHIVE_BYTES + 1);
                }
                if (bytes.length > MAX_ARCHIVE_BYTES
                        || !hash(bytes).equals(archive.get("sha256").getAsString())) {
                    throw new IOException("Bundled Bedrock archive checksum mismatch");
                }
                final int previousFiles = files.size();
                final long previousBytes = total;
                total = readArchive(bytes, files, expectedFiles, expectedBytes, total, false);
                if (files.size() - previousFiles != archive.get("files").getAsInt()
                        || total - previousBytes != archive.get("expandedBytes").getAsLong()) {
                    throw new IOException("Incomplete bundled Bedrock archive");
                }
            }
            // A shared library leaves its textures in the core image bundle. That bundle is derived
            // from the same archives, so its paths complete the manifest totals.
            if (manifest.has("images")) {
                final JsonObject images = manifest.getAsJsonObject("images");
                final byte[] bytes;
                try (InputStream input = resources.open(CORE_IMAGES)) {
                    if (input == null) throw new IOException("Missing core Bedrock image bundle");
                    bytes = input.readNBytes(MAX_ARCHIVE_BYTES + 1);
                }
                if (bytes.length > MAX_ARCHIVE_BYTES || !hash(bytes).equals(images.get("sha256").getAsString())) {
                    throw new IOException("Core Bedrock image bundle checksum mismatch");
                }
                final int previousFiles = files.size();
                final long previousBytes = total;
                total = readArchive(bytes, files, expectedFiles, expectedBytes, total, true);
                if (files.size() - previousFiles != images.get("files").getAsInt()
                        || total - previousBytes != images.get("expandedBytes").getAsLong()) {
                    throw new IOException("Incomplete core Bedrock image bundle");
                }
            }
            if (files.size() != expectedFiles || total != expectedBytes) {
                throw new IOException("Incomplete bundled Bedrock resource library");
            }
            return Map.copyOf(files);
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid bundled Bedrock manifest", invalid);
        }
    }

    /** Adds one archive's entries and returns the running expanded size. */
    private static long readArchive(final byte[] bytes, final Map<String, byte[]> files, final int expectedFiles,
            final long expectedBytes, long total, final boolean skipManifest) throws IOException {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
                // The core image bundle describes itself in its own manifest, which is not a library file.
                if (skipManifest && entry.getName().equals("manifest.json")) continue;
                validPath(entry.getName());
                if (entry.isDirectory() || files.size() >= expectedFiles) {
                    throw new IOException("Invalid bundled Bedrock archive entry");
                }
                final byte[] content = zip.readNBytes(MAX_FILE_BYTES + 1);
                if (content.length > MAX_FILE_BYTES || (total += content.length) > expectedBytes
                        || files.putIfAbsent(entry.getName(), content) != null) {
                    throw new IOException("Invalid bundled Bedrock asset size or duplicate entry");
                }
            }
        }
        return total;
    }

    /** Opens a library file by name, or a core resource by its absolute path. */
    @FunctionalInterface
    interface ResourceOpener {
        InputStream open(String name) throws IOException;
    }

    private static InputStream openResource(final String name) throws IOException {
        // Core resources live in the ViaBedrock JAR, so resolve them through one of its classes.
        final InputStream input = name.startsWith("/")
                ? BedrockProtocol.class.getResourceAsStream(name)
                : BedrockBuiltinAssets.class.getResourceAsStream(ROOT + name);
        if (input == null) throw new IOException("The add-on does not include " + name);
        return input;
    }

    static String hash(final byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static JsonObject json(final byte[] bytes) throws IOException {
        if (bytes == null || bytes.length > 8 * 1024 * 1024)
            throw new IOException("Missing or oversized built-in metadata");
        try {
            return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid built-in metadata", invalid);
        }
    }

    static Contents index(final String version, final Map<String, byte[]> files)
            throws IOException {
        try {
            final JsonObject manifest = json(files.get("manifest.json"));
            if (!PACK_ID.equals(manifest.getAsJsonObject("header").get("uuid").getAsString()))
                throw new IOException("The package has a different persona pack");
            final Map<UUID, BedrockMarketplaceAssets.Pack> pieces = new LinkedHashMap<>();
            for (final var entry : files.entrySet()) {
                if (entry.getKey().startsWith("library/")
                        || !entry.getKey().endsWith(".meta.json")
                        || entry.getValue().length == 0) continue;
                final JsonObject metadata = json(entry.getValue());
                if (!metadata.has("piece_id")) continue;
                final UUID id = UUID.fromString(metadata.get("piece_id").getAsString());
                final String prefix =
                        entry.getKey().substring(0, entry.getKey().lastIndexOf('/') + 1);
                final Map<String, byte[]> local = new LinkedHashMap<>();
                files.forEach(
                        (name, bytes) -> {
                            if (name.startsWith(prefix))
                                local.put(name.substring(prefix.length()), bytes);
                        });
                if (pieces.putIfAbsent(
                                id, new BedrockMarketplaceAssets.Pack(id.toString(), Map.copyOf(local)))
                        != null) throw new IOException("Duplicate built-in persona piece");
            }
            if (pieces.isEmpty())
                throw new IOException("The package has no built-in persona pieces");
            long pixels = 0;
            for (final var piece : pieces.entrySet()) {
                final var textures = BedrockPersonaSources.read(piece.getValue());
                for (final var texture : textures) {
                    pixels +=
                            (long) texture.image().getWidth()
                                    * texture.image().getHeight()
                                    * (texture.tintMap() == null ? 1 : 2);
                    if (pixels > 16 * 1024 * 1024)
                        throw new IOException("Decoded persona textures exceed the size limit");
                }
            }
            return new Contents(
                    version,
                    Map.copyOf(files),
                    Map.copyOf(pieces),
                    BedrockResourceLibrary.read(files));
        } catch (RuntimeException e) {
            throw new IOException("Invalid built-in persona metadata", e);
        }
    }

    private static void requireLibrary(final Map<String, byte[]> files, final String version,
            final BedrockResourceLibrary library)
            throws IOException {
        final String[] parts = version.split("\\.");
        if (parts.length != 4
                || !BedrockResourceLibrary.packName(
                        "vanilla_" + String.join(".", java.util.Arrays.copyOf(parts, 3))))
            throw new IOException("Invalid persona package version");
        final String latest = "vanilla_" + String.join(".", java.util.Arrays.copyOf(parts, 3));
        if (!library.packNames().containsAll(List.of("vanilla", "vanilla_base", latest)))
            throw new IOException("The cache is missing the versioned vanilla resource stack");
        for (final String pack : library.packNames()) {
            final JsonObject manifest = json(files.get("library/" + pack + "/manifest.json"));
            final JsonObject header = manifest.getAsJsonObject("header");
            final String expected =
                    pack.equals("vanilla_base")
                            ? "9ae3d2cc-7811-404c-b578-cb27689c8ac5"
                            : "0575c61f-a5da-4b7f-9961-ffda2908861e";
            if (!expected.equals(header.get("uuid").getAsString()))
                throw new IOException("The package has a different vanilla resource pack");
            if (!pack.equals("vanilla") && !pack.equals("vanilla_base")) {
                final String[] packVersion = pack.substring("vanilla_".length()).split("\\.");
                final var declared = header.getAsJsonArray("version");
                if (declared.size() != 3) throw new IOException("Invalid vanilla overlay version");
                for (int part = 0; part < 3; part++)
                    if (declared.get(part).getAsInt()
                            != (part < packVersion.length
                                    ? Integer.parseInt(packVersion[part])
                                    : 0))
                        throw new IOException(
                                "The vanilla overlay version does not match its directory");
            }
        }
        for (final String path : List.of(
                "models/mobs.json", "entity/player.entity.json", "animations/player.animation.json",
                "animation_controllers/player.animation_controllers.json",
                "render_controllers/player.render_controllers.json",
                "sounds/sound_definitions.json", "sounds.json", "texts/en_US.lang")) {
            final byte[] bytes = files.get("library/vanilla/" + path);
            if (bytes == null || bytes.length == 0)
                throw new IOException("The cache is missing a required player resource: " + path);
        }
        if (!hasResource(files, "sounds/", ".fsb", ".ogg", ".wav")
                || !hasResource(files, "particles/", ".json")
                || !hasResource(files, "textures/particle/", ".png", ".tga"))
            throw new IOException("The cache is missing the animation effect library");
        if (!hasResource(files, "textures/items/", ".png", ".jpg", ".tga"))
            throw new IOException("The cache is missing the vanilla image library");
    }

    private static boolean hasResource(
            final Map<String, byte[]> files, final String directory, final String... extensions) {
        return files.entrySet().stream()
                .anyMatch(
                        entry ->
                                entry.getValue().length > 0
                                        && entry.getKey().startsWith("library/vanilla/" + directory)
                                        && java.util.Arrays.stream(extensions)
                                                .anyMatch(entry.getKey()::endsWith));
    }

    static void validPath(final String name) throws IOException {
        if (name.isEmpty()
                || name.startsWith("/")
                || name.contains("\\")
                || name.contains(":")
                || name.contains("\0")
                || java.util.Arrays.stream(name.split("/", -1))
                        .anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals("..")))
            throw new IOException("Invalid persona asset path");
    }

    record Contents(
            String version,
            Map<String, byte[]> files,
            Map<UUID, BedrockMarketplaceAssets.Pack> pieces,
            BedrockResourceLibrary library) {
        JsonObject model(final String identifier) throws IOException {
            return library.model(identifier);
        }

        BedrockSoundBank.Audio sound(final String path) throws IOException {
            return BedrockSoundFile.read(library.sound(path));
        }

        ResolvedSound soundEvent(
                final String name,
                final IntUnaryOperator random,
                final float volume,
                final float pitch,
                final boolean forceNonpositional) throws IOException {
            return library.soundEvent(name, random, volume, pitch, forceNonpositional);
        }

        record ResolvedSound(
                BedrockSoundEvent event,
                BedrockSoundEvent.Selection selection,
                BedrockSoundBank.Audio audio) {}

        JsonObject particle(final String path) throws IOException {
            validPath(path);
            if (!path.startsWith("particles/") || !path.endsWith(".json"))
                throw new IOException("Invalid built-in particle path");
            return BedrockParticleDefinition.read(library.file(path));
        }

        BedrockMarketplaceAssets.Pack piece(final String id) throws IOException {
            try {
                final var piece = pieces.get(UUID.fromString(id));
                if (piece == null)
                    throw new IOException(
                            "The built-in persona piece is missing from this game version");
                return piece;
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Invalid built-in persona identity", invalid);
            }
        }
    }
}

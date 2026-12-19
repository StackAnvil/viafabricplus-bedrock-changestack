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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Reads local or account-downloaded Classic Skin packs through the same bounded format reader. */
public record BedrockClassicSkinPack(String name, List<Skin> skins, Map<String, byte[]> files) {

    public BedrockClassicSkinPack {
        skins = List.copyOf(skins);
        files = Map.copyOf(files);
    }

    private static final int MAX_ARCHIVE_BYTES = 64 * 1024 * 1024;
    private static final int MAX_METADATA_BYTES = 1024 * 1024;
    private static final int MAX_SKIN_BYTES = 8 * 1024 * 1024;

    public static BedrockClassicSkinPack read(final Path path) throws IOException {
        return read(path, name -> null);
    }

    public static BedrockClassicSkinPack read(final Path path, final BedrockClassicModel.ModelSource source) throws IOException {
        if (!Files.isRegularFile(path) || Files.size(path) > MAX_ARCHIVE_BYTES) {
            throw new IOException("The skin pack is missing or too large");
        }
        try (ZipFile zip = new ZipFile(path.toFile())) {
            validateEntries(zip);
            final Map<String, byte[]> files = new HashMap<>();
            for (final var entry : zip.stream().filter(entry -> !entry.isDirectory()).toList()) {
                files.put(entry.getName(), bytes(zip, entry.getName(), MAX_ARCHIVE_BYTES));
            }
            return read(path.getFileName().toString(), files, source);
        }
    }

    public static BedrockClassicSkinPack read(final String fallbackName, final Map<String, byte[]> files,
                                              final BedrockClassicModel.ModelSource source) throws IOException {
        return read(fallbackName, files, source, false);
    }

    static BedrockClassicSkinPack readAccountPack(final String fallbackName, final Map<String, byte[]> files,
                                                  final BedrockClassicModel.ModelSource source) throws IOException {
        return read(fallbackName, files, source, true);
    }

    private static BedrockClassicSkinPack read(final String fallbackName, final Map<String, byte[]> files,
                                               final BedrockClassicModel.ModelSource source, final boolean trusted) throws IOException {
        validateFiles(files);
        try {
            final String root = packRoot(files);
            final JsonObject manifest = json(files, root + "manifest.json");
            if (!isSkinPack(manifest)) {
                throw new IOException("The archive is not a Bedrock skin pack");
            }
            final JsonObject definitions = json(files, root + "skins.json");
            final String packId = manifest.has("header") && manifest.get("header").isJsonObject()
                ? string(manifest.getAsJsonObject("header"), "uuid") : "";
            final String canonicalPackId = packId.isBlank() ? "" : UUID.fromString(packId).toString();
            final JsonObject models = !files.containsKey(root + "geometry.json") ? null : json(files, root + "geometry.json", BedrockClassicModel.MAX_DOCUMENT_CHARS);
            final String key = string(definitions, "localization_name");
            final Map<String, String> names = translations(files, root);
            final String packName = names.getOrDefault("skinpack." + key, key);
            final List<Skin> skins = new ArrayList<>();
            final JsonArray entries = definitions.has("skins") && definitions.get("skins").isJsonArray()
                ? definitions.getAsJsonArray("skins") : new JsonArray();
            for (int index = 0; index < entries.size(); index++) {
                final JsonElement element = entries.get(index);
                if (!element.isJsonObject()) {
                    continue;
                }
                final JsonObject definition = element.getAsJsonObject();
                final String geometry = string(definition, "geometry");
                final boolean standard = "geometry.humanoid.custom".equals(geometry) || "geometry.humanoid.customSlim".equals(geometry);
                final BedrockClassicModel model;
                if (standard && !definesGeometry(models, geometry)) {
                    model = null;
                } else {
                    model = BedrockClassicModel.read(models == null ? "{}" : models.toString(), geometry, source);
                }
                final String texture = string(definition, "texture");
                if (!safePath(texture) || !texture.endsWith(".png")
                    || !files.containsKey(root + texture)) {
                    continue;
                }
                final String skinKey = string(definition, "localization_name");
                final String name = names.getOrDefault("skin." + key + "." + skinKey, skinKey);
                final String cape = trusted ? capePath(string(definition, "cape"), root, files) : null;
                skins.add(new Skin(name.isBlank() ? texture : name, root + texture, geometry.endsWith("customSlim"), model,
                    BedrockClassicOptions.read(definition, model), cape, canonicalPackId, skinKey, index));
                if (skins.size() > 256) {
                    throw new IOException("The skin pack contains too many skins");
                }
            }
            if (skins.isEmpty()) {
                throw new IOException("The skin pack has no supported Classic Skins");
            }
            return new BedrockClassicSkinPack(packName.isBlank() ? fallbackName : packName, skins, files);
        } catch (RuntimeException e) {
            throw new IOException("The skin pack metadata is invalid", e);
        }
    }

    public BufferedImage image(final Skin skin) throws IOException {
        if (!this.skins.contains(skin)) {
            throw new IOException("The skin is not in this pack");
        }
        return skin.model() == null ? BedrockAppearanceStore.readSkin(bytes(this.files, skin.texture(), MAX_SKIN_BYTES))
            : BedrockAppearanceStore.readTexture(bytes(this.files, skin.texture(), MAX_SKIN_BYTES));
    }

    public BufferedImage cape(final Skin skin) throws IOException {
        if (!this.skins.contains(skin)) throw new IOException("The skin is not in this pack");
        return skin.cape() == null ? null : BedrockAppearanceStore.readCape(bytes(this.files, skin.cape(), MAX_SKIN_BYTES));
    }

    private static String capePath(final String declared, final String root, final Map<String, byte[]> files) {
        if (declared.getBytes(StandardCharsets.UTF_8).length >= 1024) return null;
        // The native loader takes the final component for either separator.
        final String name = declared.substring(Math.max(declared.lastIndexOf('/'), declared.lastIndexOf('\\')) + 1);
        return safePath(name) && name.endsWith(".png") && files.containsKey(root + name) ? root + name : null;
    }

    private static boolean definesGeometry(final JsonObject models, final String identifier) {
        if (models == null) return false;
        if (models.has("minecraft:geometry")) {
            for (final var element : models.getAsJsonArray("minecraft:geometry")) {
                final JsonObject description = element.getAsJsonObject().getAsJsonObject("description");
                if (identifier.equals(string(description, "identifier"))) return true;
            }
            return false;
        }
        return models.keySet().stream().anyMatch(name -> name.equals(identifier) || name.startsWith(identifier + ":"));
    }

    private static String packRoot(final Map<String, byte[]> files) throws IOException {
        final List<String> roots = files.keySet().stream()
            .filter(name -> name.equals("manifest.json") || name.endsWith("/manifest.json"))
            .map(name -> name.substring(0, name.length() - "manifest.json".length()))
            .filter(root -> files.containsKey(root + "skins.json"))
            .toList();
        if (roots.size() != 1) {
            throw new IOException("The archive must contain one skin pack manifest and skins.json");
        }
        return roots.getFirst();
    }

    private static void validateEntries(final ZipFile zip) throws IOException {
        if (zip.size() > 4096) {
            throw new IOException("The skin pack contains too many files");
        }
        final Set<String> names = new HashSet<>();
        long size = 0;
        final var entries = zip.entries();
        while (entries.hasMoreElements()) {
            final ZipEntry entry = entries.nextElement();
            final String name = entry.getName();
            final String path = entry.isDirectory() && name.endsWith("/")
                ? name.substring(0, name.length() - 1) : name;
            if (!safePath(path) || !names.add(name)) {
                throw new IOException("The skin pack contains an invalid or duplicate path");
            }
            if (entry.getSize() < 0 || entry.getSize() > MAX_ARCHIVE_BYTES
                || (size += entry.getSize()) > MAX_ARCHIVE_BYTES) {
                throw new IOException("The expanded skin pack is too large");
            }
        }
    }

    private static void validateFiles(final Map<String, byte[]> files) throws IOException {
        if (files.size() > 4096) throw new IOException("The skin pack contains too many files");
        long size = 0;
        for (final var entry : files.entrySet()) {
            if (!safePath(entry.getKey())) throw new IOException("The skin pack contains an invalid path");
            if ((size += entry.getValue().length) > MAX_ARCHIVE_BYTES)
                throw new IOException("The expanded skin pack is too large");
        }
    }

    private static byte[] bytes(final Map<String, byte[]> files, final String name, final int maxBytes) throws IOException {
        final byte[] data = files.get(name);
        if (data == null || data.length > maxBytes)
            throw new IOException("Missing or oversized " + name + " in skin pack");
        return data;
    }

    private static boolean safePath(final String name) {
        if (name.isBlank() || name.startsWith("/") || name.contains("\\") || name.contains(":")) return false;
        for (final String part : name.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return false;
        }
        return true;
    }

    private static boolean isSkinPack(final JsonObject manifest) {
        if (!manifest.has("modules") || !manifest.get("modules").isJsonArray()) {
            return false;
        }
        for (final JsonElement element : manifest.getAsJsonArray("modules")) {
            if (element.isJsonObject() && "skin_pack".equals(string(element.getAsJsonObject(), "type"))) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject json(final Map<String, byte[]> files, final String name) throws IOException {
        return json(files, name, MAX_METADATA_BYTES);
    }

    private static JsonObject json(final Map<String, byte[]> files, final String name, final int limit) throws IOException {
        try {
            return JsonParser.parseString(new String(bytes(files, name, limit), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Invalid " + name + " in skin pack", e);
        }
    }

    private static Map<String, String> translations(final Map<String, byte[]> files, final String root) throws IOException {
        if (!files.containsKey(root + "texts/en_US.lang")) {
            return Map.of();
        }
        final Map<String, String> names = new HashMap<>();
        final String contents = new String(bytes(files, root + "texts/en_US.lang", MAX_METADATA_BYTES), StandardCharsets.UTF_8);
        // Marketplace packs often start their language file with a UTF-8 byte order mark.
        for (final String line : contents.replaceFirst("^\uFEFF", "").split("\\R")) {
            final int equals = line.indexOf('=');
            if (equals > 0 && !line.startsWith("#")) {
                names.put(line.substring(0, equals).trim(), line.substring(equals + 1).trim());
            }
        }
        return names;
    }

    private static byte[] bytes(final ZipFile zip, final String name, final int maxBytes) throws IOException {
        final ZipEntry entry = zip.getEntry(name);
        if (entry == null || entry.isDirectory() || entry.getSize() > maxBytes) {
            throw new IOException("Missing or oversized " + name + " in skin pack");
        }
        try (InputStream input = zip.getInputStream(entry)) {
            final byte[] bytes = input.readNBytes(maxBytes + 1);
            if (bytes.length > maxBytes) {
                throw new IOException("Oversized " + name + " in skin pack");
            }
            return bytes;
        }
    }

    private static String string(final JsonObject object, final String key) {
        return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsString() : "";
    }

    public record Skin(String name, String texture, boolean slim, BedrockClassicModel model, BedrockClassicOptions options,
                       String cape, String packId, String localizationName, int index) {
        public String skinId() {
            return this.packId.isBlank() || this.localizationName.isBlank() ? "" : this.packId + "_" + this.localizationName;
        }

        public String recipeId() {
            return this.packId.isBlank() ? "" : this.packId + "." + this.index;
        }
    }

}

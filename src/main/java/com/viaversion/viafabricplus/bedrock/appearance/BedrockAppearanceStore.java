/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.DataValues;

/** Stores the selected classic appearance separately for each Bedrock account. */
public final class BedrockAppearanceStore {

    private static final String METADATA = "appearance.json";
    private static final String CUSTOM_SKIN = "skin.png";
    private static final String PERSONA_ATLAS = "persona-atlas.png";
    private static final String PERSONA_MODEL = "persona-model.json";
    private static final String CAPE = "cape.png";
    private static final int MAX_FILE_BYTES = 8 * 1024 * 1024;

    private final Path root;
    private final Function<Selection, BufferedImage> presets;

    public BedrockAppearanceStore(final Path root) {
        this(root, selection -> BedrockProtocol.MAPPINGS.getBedrockSkinPacks().get(DataValues.VANILLA_SKIN_PACK_KEY)
            .content().getImage(selection == Selection.STEVE ? "steve.png" : "alex.png").getImage());
    }

    BedrockAppearanceStore(final Path root, final Function<Selection, BufferedImage> presets) {
        this.root = root;
        this.presets = presets;
    }

    public static String accountId(final BedrockAuthManager account) {
        if (account == null || !account.getMinecraftMultiplayerToken().hasValue()) {
            return "offline";
        }
        final String xuid = account.getMinecraftMultiplayerToken().getCached().getXuid();
        return xuid != null && xuid.matches("[0-9]+") ? xuid : "offline";
    }

    public synchronized Appearance load(final String accountId) throws IOException {
        final Path directory = this.directory(accountId);
        Selection selection = Selection.STEVE;
        boolean slim = false;
        String skinId = "";
        String capeId = "";
        Persona persona = null;
        final Path metadata = directory.resolve(METADATA);
        if (Files.isRegularFile(metadata)) {
            try {
                final JsonObject object = JsonParser.parseString(Files.readString(metadata)).getAsJsonObject();
                selection = Selection.valueOf(object.get("selection").getAsString());
                slim = object.get("slim").getAsBoolean();
                skinId = object.get("skinId").getAsString();
                capeId = object.get("capeId").getAsString();
            } catch (RuntimeException e) {
                throw new IOException("The saved Bedrock appearance is invalid", e);
            }
        }

        BufferedImage skin = switch (selection) {
            case STEVE -> this.presets.apply(Selection.STEVE);
            case ALEX -> this.presets.apply(Selection.ALEX);
            case CUSTOM -> Files.isRegularFile(directory.resolve(CUSTOM_SKIN))
                ? readPng(directory.resolve(CUSTOM_SKIN), false) : null;
            case PERSONA -> {
                if (!Files.isRegularFile(directory.resolve(PERSONA_ATLAS))
                    || !Files.isRegularFile(directory.resolve(PERSONA_MODEL))) {
                    yield null;
                }
                final BufferedImage atlas = readPng(directory.resolve(PERSONA_ATLAS), false);
                if (Files.size(directory.resolve(PERSONA_MODEL)) > MAX_FILE_BYTES) {
                    throw new IOException("The saved Bedrock character model is too large");
                }
                final JsonObject model;
                try {
                    model = JsonParser.parseString(Files.readString(directory.resolve(PERSONA_MODEL))).getAsJsonObject();
                    persona = new Persona(model.get("geometry").getAsString(), model.get("resourcePatch").getAsString(),
                        model.get("profileHash").getAsString(), model.get("armSize").getAsString(),
                        model.get("skinColor").getAsString(), model.has("profile")
                            ? BedrockPersonaProfile.fromJson(model.getAsJsonObject("profile"))
                            : new BedrockPersonaProfile(List.of(), List.of()),
                        BedrockPersonaAnimations.read(model.getAsJsonArray("animations")));
                } catch (RuntimeException e) {
                    throw new IOException("The saved Bedrock character model is invalid", e);
                }
                yield atlas;
            }
        };
        if (skin == null) {
            selection = Selection.STEVE;
            skin = this.presets.apply(Selection.STEVE);
            persona = null;
        }
        final Path capePath = directory.resolve(CAPE);
        final BufferedImage cape = Files.isRegularFile(capePath) ? readPng(capePath, true) : null;
        return new Appearance(selection, slim,
            skin, cape, skinId.isBlank() ? UUID.randomUUID().toString() : skinId,
            cape != null && capeId.isBlank() ? UUID.randomUUID().toString() : capeId, persona);
    }

    public boolean hasCustomSkin(final String accountId) {
        return Files.isRegularFile(this.directory(accountId).resolve(CUSTOM_SKIN));
    }

    public synchronized Appearance select(final String accountId, final Selection selection) throws IOException {
        final Appearance current = this.load(accountId);
        if (selection == Selection.CUSTOM && !Files.isRegularFile(this.directory(accountId).resolve(CUSTOM_SKIN))) {
            throw new IOException("Import a custom skin first");
        }
        if (selection == Selection.PERSONA && current.persona() == null) {
            throw new IOException("Load your account character first");
        }
        final Appearance updated = new Appearance(selection, current.slim(), current.skin(), current.cape(),
            UUID.randomUUID().toString(), current.capeId(), selection == Selection.PERSONA ? current.persona() : null);
        this.saveMetadata(accountId, updated);
        return this.load(accountId);
    }

    public synchronized Appearance setSlim(final String accountId, final boolean slim) throws IOException {
        final Appearance current = this.load(accountId);
        if (current.selection() == Selection.PERSONA) {
            throw new IOException("Change character arms in Character Creator");
        }
        final Appearance updated = new Appearance(current.selection(), slim, current.skin(), current.cape(),
            UUID.randomUUID().toString(), current.capeId(), current.persona());
        this.saveMetadata(accountId, updated);
        return this.load(accountId);
    }

    public synchronized Appearance importSkin(final String accountId, final Path source) throws IOException {
        return this.importSkinImage(accountId, readPng(source, false), this.load(accountId).slim());
    }

    public synchronized Appearance importSkinImage(final String accountId, final BufferedImage image, final boolean slim) throws IOException {
        validateDimensions(image.getWidth(), image.getHeight(), false);
        final Appearance current = this.load(accountId);
        final Path directory = this.directory(accountId);
        Files.createDirectories(directory);
        writePng(image, directory.resolve(CUSTOM_SKIN));
        final Appearance updated = new Appearance(Selection.CUSTOM, slim, image, current.cape(),
            UUID.randomUUID().toString(), current.capeId(), null);
        this.saveMetadata(accountId, updated);
        return updated;
    }

    public synchronized Appearance importCape(final String accountId, final Path source) throws IOException {
        final BufferedImage image = readPng(source, true);
        final Appearance current = this.load(accountId);
        final Path directory = this.directory(accountId);
        Files.createDirectories(directory);
        writePng(image, directory.resolve(CAPE));
        final Appearance updated = new Appearance(current.selection(), current.slim(), current.skin(), image,
            current.skinId(), UUID.randomUUID().toString(), current.persona());
        this.saveMetadata(accountId, updated);
        return updated;
    }

    public synchronized Appearance removeCape(final String accountId) throws IOException {
        Files.deleteIfExists(this.directory(accountId).resolve(CAPE));
        final Appearance current = this.load(accountId);
        final Appearance updated = new Appearance(current.selection(), current.slim(), current.skin(), null,
            current.skinId(), "", current.persona());
        this.saveMetadata(accountId, updated);
        return updated;
    }

    public synchronized Appearance importPersona(final String accountId, final BedrockPersonaModel.Converted converted,
                                                 final String profileHash, final String armSize,
                                                 final String skinColor, final BedrockPersonaProfile profile) throws IOException {
        if (converted == null || profile == null || !List.of("wide", "slim").contains(armSize)
            || profileHash == null || profileHash.isBlank() || profileHash.length() > 128
            || skinColor == null || !skinColor.matches("#[0-9a-fA-F]{8}")) {
            throw new IOException("The Bedrock character profile is incomplete");
        }
        final BufferedImage atlas = converted.atlas();
        validateDimensions(atlas.getWidth(), atlas.getHeight(), false);
        if (converted.geometry().length() > MAX_FILE_BYTES || converted.resourcePatch().length() > 512) {
            throw new IOException("The Bedrock character model is too large");
        }
        final Appearance current = this.load(accountId);
        final Path directory = this.directory(accountId);
        Files.createDirectories(directory);
        final JsonObject model = new JsonObject();
        model.addProperty("geometry", converted.geometry());
        model.addProperty("resourcePatch", converted.resourcePatch());
        model.addProperty("profileHash", profileHash);
        model.addProperty("armSize", armSize);
        model.addProperty("skinColor", skinColor);
        model.add("profile", profile.toJson());
        model.add("animations", BedrockPersonaAnimations.write(converted.animations()));
        if (model.toString().getBytes(StandardCharsets.UTF_8).length > MAX_FILE_BYTES) {
            throw new IOException("The assembled character exceeds the saved model size limit");
        }
        writePng(atlas, directory.resolve(PERSONA_ATLAS));
        final Path temporary = Files.createTempFile(directory, "persona-", ".json");
        try {
            Files.writeString(temporary, model.toString(), StandardCharsets.UTF_8);
            moveIntoPlace(temporary, directory.resolve(PERSONA_MODEL));
        } finally {
            Files.deleteIfExists(temporary);
        }
        final Persona persona = new Persona(converted.geometry(), converted.resourcePatch(), profileHash, armSize, skinColor, profile, converted.animations());
        final Appearance updated = new Appearance(Selection.PERSONA, "slim".equals(armSize), atlas, current.cape(),
            UUID.randomUUID().toString(), current.capeId(), persona);
        this.saveMetadata(accountId, updated);
        return updated;
    }

    private Path directory(final String accountId) {
        return this.root.resolve(accountId != null && accountId.matches("[0-9]+") ? accountId : "offline");
    }

    private void saveMetadata(final String accountId, final Appearance appearance) throws IOException {
        final JsonObject object = new JsonObject();
        object.addProperty("selection", appearance.selection().name());
        object.addProperty("slim", appearance.slim());
        object.addProperty("skinId", appearance.skinId());
        object.addProperty("capeId", appearance.capeId());
        final Path directory = this.directory(accountId);
        Files.createDirectories(directory);
        final Path temporary = Files.createTempFile(directory, "appearance-", ".json");
        try {
            Files.writeString(temporary, object.toString(), StandardCharsets.UTF_8);
            moveIntoPlace(temporary, directory.resolve(METADATA));
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static BufferedImage readPng(final Path path, final boolean cape) throws IOException {
        if (!Files.isRegularFile(path) || Files.size(path) > MAX_FILE_BYTES) {
            throw new IOException("The PNG file is missing or too large");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
            return decodePng(input, cape);
        }
    }

    static BufferedImage readSkin(final byte[] bytes) throws IOException {
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("The skin PNG is too large");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            return decodePng(input, false);
        }
    }

    private static BufferedImage decodePng(final ImageInputStream input, final boolean cape) throws IOException {
        if (input == null) {
            throw new IOException("Could not read the PNG file");
        }
        final var readers = ImageIO.getImageReaders(input);
        if (!readers.hasNext()) {
            throw new IOException("The file is not a PNG image");
        }
        final ImageReader reader = readers.next();
        try {
            if (!"png".equalsIgnoreCase(reader.getFormatName())) {
                throw new IOException("The file is not a PNG image");
            }
            reader.setInput(input);
            final int width = reader.getWidth(0);
            final int height = reader.getHeight(0);
            validateDimensions(width, height, cape);
            return reader.read(0);
        } finally {
            reader.dispose();
        }
    }

    private static void validateDimensions(final int width, final int height, final boolean cape) throws IOException {
        final boolean valid = cape ? width == height * 2 && height >= 32 && height <= 512
            : width == height && width >= 64 && width <= 1024;
        if (!valid || Integer.bitCount(width) != 1) {
            throw new IOException(cape ? "Capes must be 64x32 through 1024x512 PNGs"
                : "Skins must be square 64x64 through 1024x1024 PNGs");
        }
    }

    private static void writePng(final BufferedImage image, final Path destination) throws IOException {
        final Path temporary = Files.createTempFile(destination.getParent(), "appearance-", ".png");
        try {
            if (!ImageIO.write(image, "png", temporary.toFile())) {
                throw new IOException("Could not save the PNG image");
            }
            moveIntoPlace(temporary, destination);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void moveIntoPlace(final Path source, final Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public enum Selection {
        STEVE, ALEX, CUSTOM, PERSONA
    }

    public record Appearance(Selection selection, boolean slim, BufferedImage skin, BufferedImage cape,
                             String skinId, String capeId, Persona persona) {

        public boolean effectiveSlim() {
            return this.selection == Selection.CUSTOM || this.selection == Selection.PERSONA
                ? this.slim : this.selection == Selection.ALEX;
        }
    }

    public record Persona(String geometry, String resourcePatch, String profileHash, String armSize, String skinColor, BedrockPersonaProfile profile,
                          List<net.raphimc.viabedrock.protocol.model.SkinData.AnimationData> animations) {
        public Persona { animations = List.copyOf(animations); }
    }

}

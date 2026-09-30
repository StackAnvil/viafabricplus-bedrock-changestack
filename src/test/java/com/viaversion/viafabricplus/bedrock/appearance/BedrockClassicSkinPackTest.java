package com.viaversion.viafabricplus.bedrock.appearance;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BedrockClassicSkinPackTest {

    @TempDir
    Path directory;

    @Test
    void readsSkinModelsNamesAndTexturesFromPack() throws IOException {
        final Path archive = this.directory.resolve("skins.mcpack");
        try (ZipOutputStream zip = new ZipOutputStream(java.nio.file.Files.newOutputStream(archive))) {
            put(zip, "manifest.json", "{" +
                "\"modules\":[{\"type\":\"skin_pack\"}]}");
            put(zip, "skins.json", "{" +
                "\"localization_name\":\"example\",\"skins\":[" +
                "{\"localization_name\":\"one\",\"geometry\":\"geometry.humanoid.customSlim\",\"texture\":\"one.png\"}," +
                "{\"localization_name\":\"two\",\"geometry\":\"geometry.humanoid.custom\",\"texture\":\"two.png\"}]}");
            put(zip, "texts/en_US.lang", "skinpack.example=Example pack\nskin.example.one=First skin\n");
            put(zip, "one.png", image(64, 64));
            put(zip, "two.png", image(128, 128));
        }

        final BedrockClassicSkinPack pack = BedrockClassicSkinPack.read(archive);
        assertEquals("Example pack", pack.name());
        assertEquals(2, pack.skins().size());
        assertEquals("First skin", pack.skins().get(0).name());
        assertTrue(pack.skins().get(0).slim());
        assertEquals(128, pack.image(pack.skins().get(1)).getWidth());
    }

    @Test
    void resolvesNestedTexturesRelativeToWrappedPackRoot() throws IOException {
        final Path archive = this.directory.resolve("wrapped.mcpack");
        try (ZipOutputStream zip = new ZipOutputStream(java.nio.file.Files.newOutputStream(archive))) {
            put(zip, "Example/manifest.json", "{\"modules\":[{\"type\":\"skin_pack\"}]}");
            put(zip, "Example/skins.json", "{\"skins\":[{\"geometry\":\"geometry.humanoid.custom\",\"texture\":\"textures/skin.png\"}]}");
            put(zip, "Example/textures/skin.png", image(128, 128));
        }
        final BedrockClassicSkinPack pack = BedrockClassicSkinPack.read(archive);
        assertEquals(128, pack.image(pack.skins().getFirst()).getHeight());
    }

    @Test
    void rejectsAmbiguousPackRoots() throws IOException {
        final Path archive = this.directory.resolve("ambiguous.mcpack");
        try (ZipOutputStream zip = new ZipOutputStream(java.nio.file.Files.newOutputStream(archive))) {
            for (final String root : new String[]{"one/", "two/"}) {
                put(zip, root + "manifest.json", "{\"modules\":[{\"type\":\"skin_pack\"}]}");
                put(zip, root + "skins.json", "{}");
            }
        }
        assertThrows(IOException.class, () -> BedrockClassicSkinPack.read(archive));
    }

    @Test
    void rejectsTexturesOutsideThePackRoot() throws IOException {
        final Path archive = this.directory.resolve("invalid.mcpack");
        try (ZipOutputStream zip = new ZipOutputStream(java.nio.file.Files.newOutputStream(archive))) {
            put(zip, "manifest.json", "{\"modules\":[{\"type\":\"skin_pack\"}]}");
            put(zip, "skins.json", "{" +
                "\"skins\":[{\"geometry\":\"geometry.humanoid.custom\",\"texture\":\"../skin.png\"}]}");
            put(zip, "../skin.png", image(64, 64));
        }

        assertThrows(IOException.class, () -> BedrockClassicSkinPack.read(archive));
    }

    private static void put(final ZipOutputStream zip, final String name, final String value) throws IOException {
        put(zip, name, value.getBytes(StandardCharsets.UTF_8));
    }

    private static void put(final ZipOutputStream zip, final String name, final byte[] value) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(value);
        zip.closeEntry();
    }

    private static byte[] image(final int width, final int height) throws IOException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", bytes);
        return bytes.toByteArray();
    }

}

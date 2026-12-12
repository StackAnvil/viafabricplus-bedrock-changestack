package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.XZOutputStream;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockSharedCoreImagesTest {
    private static final String MODEL = "library/vanilla/models/mobs.json";
    private static final String TEXTURE = "library/vanilla/textures/pixels.png";

    @Test
    void restoresSharedTexturesFromTheCoreImageBundle() throws Exception {
        final byte[] archive = zip(Map.of(MODEL, new byte[] {1}));
        final byte[] images = zip(Map.of("manifest.json", new byte[] {9, 9}, TEXTURE, new byte[] {2, 3}));
        final var files = BedrockBuiltinAssets.readFiles(manifest(archive, images), "1.26.51", open(archive, images));
        assertEquals(2, files.size());
        assertArrayEquals(new byte[] {1}, files.get(MODEL));
        assertArrayEquals(new byte[] {2, 3}, files.get(TEXTURE));
    }

    @Test
    void rejectsAChangedCoreImageBundle() throws Exception {
        final byte[] archive = zip(Map.of(MODEL, new byte[] {1}));
        final byte[] images = zip(Map.of(TEXTURE, new byte[] {2, 3}));
        final var manifest = manifest(archive, images);
        final byte[] changed = images.clone();
        changed[changed.length - 1] ^= 1;
        assertThrows(IOException.class,
                () -> BedrockBuiltinAssets.readFiles(manifest, "1.26.51", open(archive, changed)));
    }

    @Test
    void rejectsACoreImageThatRepeatsAnArchiveResource() throws Exception {
        final byte[] archive = zip(Map.of(TEXTURE, new byte[] {1}));
        final byte[] images = zip(Map.of(TEXTURE, new byte[] {2, 3}));
        assertThrows(IOException.class,
                () -> BedrockBuiltinAssets.readFiles(manifest(archive, images), "1.26.51", open(archive, images)));
    }

    private static BedrockBuiltinAssets.ResourceOpener open(final byte[] archive, final byte[] images) {
        return name -> new ByteArrayInputStream(name.equals(BedrockBuiltinAssets.CORE_IMAGES) ? images : archive);
    }

    /** One one-byte file in the archive, and one two-byte image in the core bundle. */
    private static JsonObject manifest(final byte[] archive, final byte[] images) {
        final var manifest = new JsonObject();
        manifest.addProperty("format", 1);
        manifest.addProperty("version", "1.26.51.1");
        manifest.addProperty("protocolVersion", "1.26.51");
        manifest.addProperty("files", 2);
        manifest.addProperty("expandedBytes", 3);
        final var entry = new JsonObject();
        entry.addProperty("name", "builtin-01.zip.xz");
        entry.addProperty("sha256", BedrockBuiltinAssets.hash(archive));
        entry.addProperty("files", 1);
        entry.addProperty("expandedBytes", 1);
        final var archives = new JsonArray();
        archives.add(entry);
        manifest.add("archives", archives);
        final var shared = new JsonObject();
        shared.addProperty("sha256", BedrockBuiltinAssets.hash(images));
        shared.addProperty("files", 1);
        shared.addProperty("expandedBytes", 2);
        manifest.add("images", shared);
        return manifest;
    }

    /** A ZIP inside one xz stream, like the bundled archives. */
    private static byte[] zip(final Map<String, byte[]> entries) throws IOException {
        final var output = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(new XZOutputStream(output, new LZMA2Options()))) {
            for (final var entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }
}

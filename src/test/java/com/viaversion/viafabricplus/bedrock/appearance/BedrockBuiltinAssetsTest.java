package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

final class BedrockBuiltinAssetsTest {
    @TempDir Path directory;

    @Test
    void preservesSharedOffsetsNestedFilesAndLooseStubs() throws Exception {
        final byte[] bytes = archive();
        final var files = BedrockBrArchive.read(bytes);
        assertArrayEquals(new byte[] {1, 2, 3}, files.get("nested/one"));
        assertArrayEquals(files.get("nested/one"), files.get("two"));
        assertFalse(files.containsKey("loose.png"));
        Files.createDirectories(directory.resolve("__brarchive/pieces/test"));
        Files.createDirectories(directory.resolve("pieces/test"));
        Files.write(directory.resolve("__brarchive/pieces/test.brarchive"), bytes);
        Files.write(directory.resolve("pieces/test/loose.png"), new byte[] {4});
        final var unpacked = BedrockBuiltinAssets.unpack(directory);
        assertArrayEquals(new byte[] {4}, unpacked.get("pieces/test/loose.png"));
        assertArrayEquals(new byte[] {1, 2, 3}, unpacked.get("pieces/test/nested/one"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"vanilla", "vanilla_base", "vanilla_1.14", "vanilla_1.26.51"})
    void unpacksModelArchivesUnderTheirLibraryRoot(final String pack) throws Exception {
        final String root = "library/" + pack + "/";
        Files.createDirectories(directory.resolve(root + "__brarchive/models"));
        Files.write(directory.resolve(root + "__brarchive/models/entity.brarchive"), archive());
        final var unpacked = BedrockBuiltinAssets.unpack(directory);
        assertArrayEquals(new byte[] {1, 2, 3}, unpacked.get(root + "models/entity/nested/one"));
        assertEquals(2, unpacked.size());
    }

    @Test
    void boundsInputAndExpandedBytesSeparately() throws Exception {
        Files.createDirectories(directory.resolve("__brarchive"));
        Files.write(directory.resolve("__brarchive/pieces.brarchive"), archive());
        Files.write(directory.resolve("loose.png"), new byte[10]);
        // Input is 797 bytes and the logical output is 16 bytes. Counting both
        // representations together would incorrectly reject the 800-byte limit.
        assertEquals(3, BedrockBuiltinAssets.unpack(directory, 800).size());
        assertThrows(IOException.class, () -> BedrockBuiltinAssets.unpack(directory, 796));

        Files.delete(directory.resolve("loose.png"));
        Files.write(directory.resolve("__brarchive/pieces.brarchive"), sharedArchive(2, 1024));
        // Shared offsets fit in 1552 input bytes but expand to 2048 logical bytes.
        assertThrows(IOException.class, () -> BedrockBuiltinAssets.unpack(directory, 1700));
        assertEquals(2, BedrockBuiltinAssets.unpack(directory, 2048).size());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void mergesIdenticalOverlapsAndRejectsConflictingContents(final boolean nestedArchive)
            throws Exception {
        Files.createDirectories(directory.resolve("__brarchive/pieces"));
        Files.write(directory.resolve("__brarchive/pieces.brarchive"), archive());
        final Path overlap;
        final byte[] bytes;
        if (nestedArchive) {
            overlap = directory.resolve("__brarchive/pieces/nested.brarchive");
            bytes = archive();
            descriptor(ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN), 0, "one", 0, 3);
        } else {
            overlap = directory.resolve("pieces/nested/one");
            Files.createDirectories(overlap.getParent());
            bytes = new byte[] {1, 2, 3};
        }
        Files.write(overlap, bytes);
        final var unpacked = BedrockBuiltinAssets.unpack(directory);
        assertArrayEquals(new byte[] {1, 2, 3}, unpacked.get("pieces/nested/one"));
        assertEquals(nestedArchive ? 3 : 2, unpacked.size());

        bytes[bytes.length - 1] = 99;
        Files.write(overlap, bytes);
        assertThrows(IOException.class, () -> BedrockBuiltinAssets.unpack(directory));
    }

    @Test
    void countsOverlappingFilesOnceWithoutRelaxingByteLimits() throws Exception {
        Files.createDirectories(directory.resolve("__brarchive"));
        Files.createDirectories(directory.resolve("pieces"));
        Files.write(directory.resolve("__brarchive/pieces.brarchive"), sharedArchive(12, 4096));
        final byte[] loose = new byte[4096];
        java.util.Arrays.fill(loose, (byte) 42);
        Files.write(directory.resolve("pieces/file0"), loose);
        final long expandedBytes = 12L * loose.length;
        assertEquals(12, BedrockBuiltinAssets.unpack(directory, expandedBytes).size());
        assertThrows(IOException.class, () -> BedrockBuiltinAssets.unpack(directory, expandedBytes - 1));
    }

    @Test
    void cachesExpandedLibrariesAboveTheRawFileLimitAndBoundsTheirLogicalCount() throws Exception {
        final Path cache = directory.resolve("cache/images.zip");
        final var first = BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package", staging -> {
            fixture(staging);
            final Path archives = staging.resolve("__brarchive/pieces");
            Files.createDirectories(archives);
            for (int index = 0; index < 3; index++)
                Files.write(archives.resolve("layer" + index + ".brarchive"), sharedArchive(3000, 1));
        });
        assertTrue(first.files().size() > 8192);
        final var restored = BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package",
                staging -> fail("A valid expanded cache must not download again"));
        assertEquals(first.files().keySet(), restored.files().keySet());
        assertArrayEquals(new byte[] {42}, restored.files().get("pieces/layer2/file2999"));

        final Path raw = directory.resolve("oversized");
        Files.createDirectories(raw.resolve("__brarchive"));
        final byte[] archive = sharedArchive(4096, 1);
        for (int index = 0; index < 8; index++)
            Files.write(raw.resolve("__brarchive/layer" + index + ".brarchive"), archive);
        Files.createDirectories(raw.resolve("layer0"));
        Files.write(raw.resolve("layer0/file0"), new byte[] {42});
        assertEquals(32768, BedrockBuiltinAssets.unpack(raw).size());
        Files.write(raw.resolve("extra.png"), new byte[] {1});
        assertThrows(IOException.class, () -> BedrockBuiltinAssets.unpack(raw));
    }

    private static byte[] sharedArchive(final int count, final int payloadSize) {
        final ByteBuffer bytes = ByteBuffer.allocate(16 + count * 256 + payloadSize).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putLong(0x267052A0B125277DL).putInt(count).putInt(1);
        for (int index = 0; index < count; index++)
            descriptor(bytes, index, "file" + index, 0, payloadSize);
        java.util.Arrays.fill(bytes.array(), 16 + count * 256, bytes.capacity(), (byte) 42);
        return bytes.array();
    }

    @Test
    void resolvesLibraryModelsAfterCacheReadback() throws Exception {
        final var contents =
                BedrockBuiltinAssets.cached(
                        directory.resolve("cache/version.zip"),
                        "1.26.51.1",
                        "package",
                        BedrockBuiltinAssetsTest::fixture);
        final var skin =
                BedrockClassicModel.read(
                        "{\"geometry.child:geometry.humanoid\":{\"bones\":[{\"name\":\"hat\",\"parent\":\"body\"}]}}",
                        "geometry.child",
                        contents::model);
        assertEquals(
                2,
                org.cube.converter.model.impl.bedrock.BedrockGeometryModel.fromJson(skin.geometry())
                        .getFirst()
                        .getParents()
                        .size());
        assertNull(contents.model("geometry.absent"));
    }

    @Test
    void rejectsUnsignedOffsetsTraversalDuplicatesAndUnsupportedVersions() {
        for (final int field : new int[] {8, 16 + 248, 16 + 252}) {
            final byte[] invalid = archive();
            ByteBuffer.wrap(invalid).order(ByteOrder.LITTLE_ENDIAN).putInt(field, -1);
            assertThrows(IOException.class, () -> BedrockBrArchive.read(invalid));
        }
        final byte[] version = archive();
        ByteBuffer.wrap(version).order(ByteOrder.LITTLE_ENDIAN).putInt(12, 2);
        assertThrows(IOException.class, () -> BedrockBrArchive.read(version));
        for (final String name :
                new String[] {"../outside", "/absolute", "one//two", "nested/one"}) {
            final byte[] invalid = archive();
            descriptor(ByteBuffer.wrap(invalid).order(ByteOrder.LITTLE_ENDIAN), 1, name, 0, 3);
            assertThrows(IOException.class, () -> BedrockBrArchive.read(invalid));
        }
    }

    @Test
    void decodesTintMaskChannelsAndBothImageOrigins() throws Exception {
        final int[] colors = {0x00FF0000, 0x0000FF00, 0x000000FF, 0xFF000000};
        for (final int descriptor : new int[] {8, 0x28, 0x18, 0x38}) {
            final ByteBuffer bytes = ByteBuffer.allocate(18 + 16).order(ByteOrder.LITTLE_ENDIAN);
            bytes.put(2, (byte) 2);
            bytes.putShort(12, (short) 2);
            bytes.putShort(14, (short) 2);
            bytes.put(16, (byte) 32);
            bytes.put(17, (byte) descriptor);
            bytes.position(18);
            for (final int color : colors) bytes.putInt(color);
            final var image = BedrockPersonaSources.tga(bytes.array());
            for (int row = 0; row < 2; row++)
                for (int column = 0; column < 2; column++) {
                    final int x = (descriptor & 0x10) != 0 ? 1 - column : column;
                    final int y = (descriptor & 0x20) != 0 ? row : 1 - row;
                    assertEquals(colors[row * 2 + column], image.getRGB(x, y));
                }
            assertThrows(
                    IOException.class,
                    () -> BedrockPersonaSources.tga(java.util.Arrays.copyOf(bytes.array(), 25)));
        }
    }

    @Test
    void decodesCompressedMapsAndRejectsTruncatedOrOversizedRuns() throws Exception {
        final ByteBuffer bytes =
                ByteBuffer.allocate(18 + 1 + 8 + 1 + 4).order(ByteOrder.LITTLE_ENDIAN);
        bytes.put(2, (byte) 10);
        bytes.putShort(12, (short) 2);
        bytes.putShort(14, (short) 2);
        bytes.put(16, (byte) 32);
        bytes.put(17, (byte) 0x28);
        bytes.position(18);
        bytes.put((byte) 1).putInt(0x00FF0000).putInt(0x0000FF00);
        bytes.put((byte) 0x81).putInt(0xFF7F8100);
        final var image = BedrockPersonaSources.tga(bytes.array());
        assertEquals(0x00FF0000, image.getRGB(0, 0));
        assertEquals(0x0000FF00, image.getRGB(1, 0));
        assertEquals(0xFF7F8100, image.getRGB(0, 1));
        assertEquals(0xFF7F8100, image.getRGB(1, 1));
        assertThrows(
                IOException.class,
                () ->
                        BedrockPersonaSources.tga(
                                java.util.Arrays.copyOf(bytes.array(), bytes.capacity() - 1)));
        bytes.put(27, (byte) 0x82);
        assertThrows(IOException.class, () -> BedrockPersonaSources.tga(bytes.array()));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6, 7})
    void refreshesOlderCachesBeforeResolvingNativeResources(final int format) throws Exception {
        final Path cache = directory.resolve("cache/version.zip");
        final AtomicInteger downloads = new AtomicInteger();
        final BedrockBuiltinAssets.Acquisition acquire =
                root -> {
                    downloads.incrementAndGet();
                    fixture(root);
                };
        BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package", acquire);
        final Path old = directory.resolve("old.zip");
        try (var input = new java.util.zip.ZipInputStream(Files.newInputStream(cache));
                var output = new java.util.zip.ZipOutputStream(Files.newOutputStream(old))) {
            for (java.util.zip.ZipEntry entry; (entry = input.getNextEntry()) != null; ) {
                byte[] bytes = input.readAllBytes();
                if (entry.getName().equals(".asset-cache.json")) {
                    final var metadata =
                            com.google.gson.JsonParser.parseString(
                                            new String(bytes, StandardCharsets.UTF_8))
                                    .getAsJsonObject();
                    metadata.addProperty("format", format);
                    bytes = metadata.toString().getBytes(StandardCharsets.UTF_8);
                }
                output.putNextEntry(new java.util.zip.ZipEntry(entry.getName()));
                output.write(bytes);
                output.closeEntry();
            }
        }
        Files.move(old, cache, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        assertNotNull(
                BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package", acquire)
                        .model("geometry.humanoid"));
        assertEquals(2, downloads.get());
    }

    @Test
    void preservesOpaqueEffectResourcesAndRejectsIncompleteRefreshes() throws Exception {
        final Path cache = directory.resolve("cache/effects.zip");
        final var first =
                BedrockBuiltinAssets.cached(
                        cache, "1.26.51.1", "package-a", BedrockBuiltinAssetsTest::fixture);
        final var second =
                BedrockBuiltinAssets.cached(
                        cache,
                        "1.26.51.1",
                        "package-a",
                        staging -> fail("A complete cache must not download again"));
        final byte[] saved = Files.readAllBytes(cache);
        for (final String path : java.util.List.of(
                "sounds.json", "sounds/sound_definitions.json", "sounds/emote/clap.fsb", "texts/en_US.lang",
                "particles/basic_bubble.json", "textures/particle/particles.png", "textures/items/bread.png")) {
            final String key = "library/vanilla/" + path;
            assertArrayEquals(first.files().get(key), second.files().get(key));
            assertThrows(
                    IOException.class,
                    () ->
                            BedrockBuiltinAssets.cached(
                                    cache,
                                    "1.26.51.1",
                                    "package-b",
                                    staging -> {
                                        fixture(staging);
                                        Files.delete(staging.resolve(key));
                                    }));
            assertArrayEquals(saved, Files.readAllBytes(cache));
        }
        try (var files = Files.list(cache.getParent())) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void reusesChecksummedCacheAndKeepsOldCacheWhenRefreshFails() throws Exception {
        final Path cache = directory.resolve("persona/1.26.51.1.zip");
        final AtomicInteger downloads = new AtomicInteger();
        final BedrockBuiltinAssets.Acquisition acquire =
                staging -> {
                    downloads.incrementAndGet();
                    fixture(staging);
                };
        final var first = BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package-a", acquire);
        final var second = BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package-a", acquire);
        assertEquals(1, downloads.get());
        assertArrayEquals(
                first.files().get("pieces/test/texture.png"),
                second.files().get("pieces/test/texture.png"));
        final byte[] saved = Files.readAllBytes(cache);
        for (final String pack : java.util.List.of("vanilla_base", "vanilla_1.26.51")) {
            assertThrows(IOException.class, () -> BedrockBuiltinAssets.cached(cache,
                    "1.26.51.1", "package-b", staging -> {
                        fixture(staging);
                        Files.delete(staging.resolve("library/" + pack + "/manifest.json"));
                    }));
            assertArrayEquals(saved, Files.readAllBytes(cache));
        }
        assertThrows(IOException.class, () -> BedrockBuiltinAssets.cached(cache,
                "1.26.51.1", "package-b", staging -> {
                    fixture(staging);
                    Files.writeString(staging.resolve("library/vanilla_1.26.51/manifest.json"),
                            "{\"header\":{\"uuid\":\"0575c61f-a5da-4b7f-9961-ffda2908861e\",\"version\":[1,26,50]}}");
                }));
        assertArrayEquals(saved, Files.readAllBytes(cache));
        assertThrows(
                IOException.class,
                () ->
                        BedrockBuiltinAssets.cached(
                                cache,
                                "1.26.52.3",
                                "package-b",
                                staging -> {
                                    throw new IOException("Unavailable package");
                                }));
        assertArrayEquals(saved, Files.readAllBytes(cache));
        final var malformedSample = new com.google.gson.JsonObject();
        malformedSample.add("sounds", new com.google.gson.JsonObject());
        final var malformedCatalog = new com.google.gson.JsonObject();
        malformedCatalog.add("test", malformedSample);
        for (final byte[] invalid : new byte[][] {
            new byte[] {0, 1, (byte) 255, 2},
            malformedCatalog.toString().getBytes(StandardCharsets.UTF_8)
        }) {
            assertThrows(IOException.class, () -> BedrockBuiltinAssets.cached(
                    cache, "1.26.51.1", "package-b", staging -> {
                        fixture(staging);
                        Files.write(staging.resolve("library/vanilla/sounds/sound_definitions.json"), invalid);
                    }));
            assertArrayEquals(saved, Files.readAllBytes(cache));
        }
        Files.write(cache, new byte[] {1, 2, 3});
        BedrockBuiltinAssets.cached(cache, "1.26.51.1", "package-a", acquire);
        assertEquals(2, downloads.get());
        try (var files = Files.list(cache.getParent())) {
            assertEquals(1, files.count());
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_OFFICIAL_PERSONA", matches = ".+")
    void readsAcquiredAssetsAndSamplesAllFourBuiltInEmotes() throws Exception {
        final var files =
                BedrockBuiltinAssets.unpack(Path.of(System.getenv("STACKANVIL_OFFICIAL_PERSONA")));
        final var assets = BedrockBuiltinAssets.index("1.26.51.1", files);
        for (final String id :
                new String[] {
                    "4c8ae710-df2e-47cd-814d-cc7bf21a3d67",
                    "9a469a61-c83b-4ba9-b507-bdbe64430582",
                    "ce5c0300-7f03-455d-aaf1-352e4927b54d",
                    "17428c4c-3813-4ea1-b3a9-d6a32f83afca"
                }) {
            final var emote = BedrockEmotes.read(assets.piece(id));
            assertTrue(emote.animation().length() > 0);
            final var playback = emote.animation().playback();
            for (float time = 0; time <= emote.animation().length(); time += 1F / 60) {
                final var pose = playback.sample(time, Map.of());
                assertFalse(pose.isEmpty());
                pose.values()
                        .forEach(
                                bone -> {
                                    assertTrue(Float.isFinite(bone.position().y()));
                                    assertTrue(Float.isFinite(bone.rotation().x()));
                                });
            }
        }
        final var eyes = assets.piece("a0f263b3-e093-4c85-aadb-3759417898ff");
        assertNotNull(eyes.files().get("standard_neutral_and_blink.png"));
        assertNotNull(eyes.files().get("standard_neutral_and_blink.tga"));
        final var source = BedrockPersonaSources.read(eyes).getFirst();
        assertTrue(source.face());
        assertEquals(2, source.frames());
        assertEquals(0x00FF0000, source.tintMap().getRGB(10, 12));
        assertEquals(0x000000FF, source.tintMap().getRGB(9, 12));
        assertEquals(0xFF000000, source.tintMap().getRGB(9, 44));
        assertNotNull(
                assets.piece("1042557f-d1f9-44e3-ba78-f404e8fb7363")
                        .files()
                        .get("medium.geometry.json"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PACKAGE_REQUEST", matches = ".+")
    void acquiresThroughTheBundledHelperAndReusesTheVersionedCache() throws Exception {
        final var request =
                com.google.gson.JsonParser.parseString(
                                Files.readString(
                                        Path.of(System.getenv("STACKANVIL_PACKAGE_REQUEST"))))
                        .getAsJsonObject();
        final var helper = BedrockPackageHelper.install(directory.resolve("helpers"));
        final Path cache = directory.resolve("cache/1.26.51.1.zip");
        final AtomicInteger downloads = new AtomicInteger();
        final BedrockBuiltinAssets.Acquisition acquire =
                staging -> {
                    downloads.incrementAndGet();
                    request.addProperty("output", staging.toAbsolutePath().toString());
                    BedrockPackageHelper.acquire(helper, request);
                };
        final var first =
                BedrockBuiltinAssets.cached(
                        cache, "1.26.51.1", request.get("headerSha256").getAsString(), acquire);
        final var second =
                BedrockBuiltinAssets.cached(
                        cache, "1.26.51.1", request.get("headerSha256").getAsString(), acquire);
        assertEquals(1, downloads.get());
        assertTrue(first.pieces().size() > 30);
        assertEquals(first.pieces().keySet(), second.pieces().keySet());
        assertEquals(57, second.library().packNames().size());
        assertEquals(
                72,
                second.library()
                        .entity("minecraft:player")
                        .getAsJsonObject("description")
                        .getAsJsonObject("animations")
                        .size());
        assertTrue(second.library().soundDefinitions().size() >= 1800);
        final var playback =
                BedrockActorAnimation.read(second.library(), BedrockClassicOptions.EMPTY)
                        .playback();
        final var frame =
                new BedrockActorAnimation.Frame(
                        Map.of("is_alive", true),
                        Map.of("is_paperdoll", 1F, "gliding_speed_value", 1F));
        playback.sample(0, frame);
        assertFalse(playback.sample(0.1F, frame).isEmpty());
        assertNotNull(second.files().get("library/vanilla/sounds/sound_definitions.json"));
        assertTrue(second.files().keySet().stream().anyMatch(path ->
                path.startsWith("library/vanilla/sounds/") && path.endsWith(".fsb")));
        assertTrue(second.files().keySet().stream().anyMatch(path ->
                path.startsWith("library/vanilla/particles/") && path.endsWith(".json")));
        for (final String texture : java.util.List.of(
                "textures/particle/particles.png", "textures/particle/campfire_smoke.png",
                "textures/flame_atlas.png"))
            assertNotNull(second.files().get("library/vanilla/" + texture), texture);
        final var model =
                BedrockClassicModel.read(
                        "{\"geometry.child:geometry.humanoid\":{\"bones\":[]}}",
                        "geometry.child",
                        second::model);
        assertTrue(
                org.cube.converter.model.impl.bedrock.BedrockGeometryModel.fromJson(
                                        model.geometry())
                                .getFirst()
                                .getParents()
                                .size()
                        >= 6);
        assertNotNull(second.model("geometry.zombie"));
        int inherited = 0;
        assertNotNull(second.model("geometry.llamaspit"));
        final var legacy =
                com.google.gson.JsonParser.parseString(
                                new String(
                                        second.files().get("library/vanilla/models/mobs.json"),
                                        StandardCharsets.UTF_8))
                        .getAsJsonObject();
        for (final String name : legacy.keySet()) {
            if (!name.startsWith("geometry.") || !name.contains(":")) continue;
            final String identifier = name.split(":", -1)[0];
            final var resolved =
                    assertDoesNotThrow(
                            () -> BedrockClassicModel.read("{}", identifier, second::model),
                            identifier);
            assertFalse(
                    org.cube.converter.model.impl.bedrock.BedrockGeometryModel.fromJson(
                                    resolved.geometry())
                            .getFirst()
                            .getParents()
                            .isEmpty());
            inherited++;
        }
        assertTrue(inherited >= 7);
        assertTrue(
                BedrockEmotes.read(second.piece("4c8ae710-df2e-47cd-814d-cc7bf21a3d67"))
                                .animation()
                                .length()
                        > 0);
    }

    private static void fixture(final Path root) throws IOException {
        for (final String file :
                java.util.List.of(
                        "entity/player.entity.json",
                        "animations/player.animation.json",
                        "animation_controllers/player.animation_controllers.json",
                        "render_controllers/player.render_controllers.json",
                        "sounds/sound_definitions.json", "sounds.json", "texts/en_US.lang")) {
            final Path path = root.resolve("library/vanilla/" + file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "{}");
        }
        for (final String pack : java.util.List.of("vanilla", "vanilla_base", "vanilla_1.26.51")) {
            final Path manifest = root.resolve("library/" + pack + "/manifest.json");
            Files.createDirectories(manifest.getParent());
            final String uuid =
                    pack.equals("vanilla_base")
                            ? "9ae3d2cc-7811-404c-b578-cb27689c8ac5"
                            : "0575c61f-a5da-4b7f-9961-ffda2908861e";
            Files.writeString(
                    manifest, "{\"header\":{\"uuid\":\"" + uuid + "\",\"version\":[1,26,51]}}");
        }
        // Cache storage keeps compiled particles, textures, and sound banks opaque.
        for (final String file : java.util.List.of(
                "sounds/emote/clap.fsb", "particles/basic_bubble.json",
                "textures/particle/particles.png", "textures/items/bread.png")) {
            final Path path = root.resolve("library/vanilla/" + file);
            Files.createDirectories(path.getParent());
            Files.write(path, new byte[] {0, 1, (byte) 255, 2});
        }
        Files.writeString(
                root.resolve("manifest.json"),
                "{\"header\":{\"uuid\":\"2099de18-429a-465a-a49b-fc4710a17bb3\"}}");
        Files.createDirectories(root.resolve("library/vanilla/models"));
        Files.writeString(
                root.resolve("library/vanilla/models/mobs.json"),
                "{\"geometry.humanoid\":{\"bones\":[{\"name\":\"body\"}]}}");
        Files.createDirectories(root.resolve("pieces/test"));
        Files.writeString(
                root.resolve("pieces/test/test.meta.json"),
                "{\"piece_id\":\"00000000-0000-0000-0000-000000000001\"}");
        Files.write(root.resolve("pieces/test/texture.png"), new byte[] {1, 2, 3});
    }

    private static byte[] archive() {
        final ByteBuffer bytes =
                ByteBuffer.allocate(16 + 3 * 256 + 3).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putLong(0x267052A0B125277DL).putInt(3).putInt(1);
        descriptor(bytes, 0, "nested/one", 0, 3);
        descriptor(bytes, 1, "two", 0, 3);
        descriptor(bytes, 2, "loose.png", 0, 0);
        bytes.position(16 + 3 * 256);
        bytes.put(new byte[] {1, 2, 3});
        return bytes.array();
    }

    private static void descriptor(
            final ByteBuffer bytes,
            final int index,
            final String name,
            final int offset,
            final int size) {
        final byte[] encoded = name.getBytes(StandardCharsets.UTF_8);
        bytes.position(16 + index * 256);
        bytes.put((byte) encoded.length).put(encoded);
        bytes.position(16 + index * 256 + 248);
        bytes.putInt(offset).putInt(size);
    }
}

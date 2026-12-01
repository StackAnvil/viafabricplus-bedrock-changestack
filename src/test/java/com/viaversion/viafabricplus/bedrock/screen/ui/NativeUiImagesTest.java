/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.raphimc.viabedrock.api.resourcepack.ui.JsonUiProgram;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

final class NativeUiImagesTest {
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final String MISSING_TEXTURE = JsonUiProgram.textureId("textures/misc/missing_texture.png");

    @Test
    void drawsNineSliceInteriorsThatSampleOneTexturePointButSkipsEmptyDestinations() {
        // The native 1.26.60.5 Black texture is 2x2 with one-pixel borders and a 2x2 base.
        final JsonObject properties = new JsonObject();
        properties.addProperty("texture", texture(0));
        properties.addProperty("nineslice_size", 1);
        final var node = new NativeUiScene.Node("background", "image", properties, List.of(), Integer.MIN_VALUE);
        final var id = Identifier.parse(texture(0));
        final var graphics = mock(GuiGraphicsExtractor.class);
        final var animations = new NativeUiAnimations();
        try (final var images = spy(new NativeUiImages())) {
            doReturn(new NativeUiImages.Image(id, 2, 2, null)).when(images).image(node);
            final var bounds = new NativeUiLayout.Rect(0, 0, 640, 360);
            final var box = new NativeUiLayout.Box(node, bounds, bounds, new NativeUiLayout.Size(2, 2), bounds, 0, List.of());
            images.draw(graphics, box, 0xFFFFFFFF, animations);
            verify(graphics).innerBlit(RenderPipelines.GUI_TEXTURED, id, 1, 639, 1, 359,
                .5F, .5F, .5F, .5F, 0xFFFFFFFF);

            clearInvocations(graphics);
            final var empty = new NativeUiLayout.Rect(0, 0, 0, 360);
            images.draw(graphics, new NativeUiLayout.Box(node, empty, bounds, new NativeUiLayout.Size(2, 2), empty, 0, List.of()),
                0xFFFFFFFF, animations);
            verifyNoInteractions(graphics);
        }
    }

    @ParameterizedTest
    @CsvSource({"16,12", "963,5916"})
    void retainsFrameStripsAcrossMetadataEvictionAndSourceReload(final int width, final int height) throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var resource = mock(Resource.class);
        final var originalSource = mock(PackResources.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.of(resource));
        when(resource.source()).thenReturn(originalSource);
        when(resource.open()).thenAnswer(_ -> new ByteArrayInputStream(PNG_SIGNATURE));
        final var pixels = mock(NativeImage.class);
        when(pixels.getWidth()).thenReturn(width);
        when(pixels.getHeight()).thenReturn(height);
        try (final var singleton = mockStatic(Minecraft.class);
             final var decoder = mockStatic(NativeImage.class);
             final var images = new NativeUiImages()) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            decoder.when(() -> NativeImage.read(any(InputStream.class))).thenReturn(pixels);
            final var first = images.image(texture(0));
            for (int i = 1; i < 256; i++) assertNotNull(images.image(texture(i)));
            assertSame(first, images.image(texture(0)));
            assertNotNull(images.image(texture(256)));
            assertSame(first, images.image(texture(0)));
            verify(resource, times(257)).open();
            assertNotNull(images.image(texture(1)));
            verify(resource, times(258)).open();
            assertFalse(images.failed());

            final var replacementSource = mock(PackResources.class);
            when(resource.source()).thenReturn(replacementSource);
            final var replacement = images.image(texture(0));
            assertNotSame(first, replacement);
            assertSame(replacementSource, replacement.source());
            assertEquals(width, replacement.width());
            assertEquals(height, replacement.height());
            verify(resource, times(259)).open();
        }
    }

    @Test
    void hidesAuthoredMissingDecorationsAndRecoversRequiredImagesWhenTheirSourceChanges() throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.empty());
        try (final var singleton = mockStatic(Minecraft.class);
             final var decoder = mockStatic(NativeImage.class);
             final var images = new NativeUiImages()) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final JsonObject properties = new JsonObject();
            properties.addProperty("texture", texture(0));
            properties.addProperty("allow_debug_missing_texture", false);
            final var decoration = new NativeUiScene.Node("decoration", "image", properties, List.of(), Integer.MIN_VALUE);
            assertNull(images.image(decoration));
            assertFalse(images.failed());
            properties.remove("allow_debug_missing_texture");
            assertNull(images.image(decoration));
            assertTrue(images.failed());
            assertEquals(texture(0), images.missing());
            verify(resources).getResource(Identifier.parse(MISSING_TEXTURE));
            assertThrows(IllegalArgumentException.class, () -> images.image(texture(0)));

            final var resource = mock(Resource.class);
            when(resources.getResource(any())).thenReturn(Optional.of(resource));
            when(resource.source()).thenReturn(mock(PackResources.class));
            when(resource.open()).thenThrow(new IOException());
            assertThrows(IllegalArgumentException.class, () -> images.image(texture(0)));
            assertThrows(IllegalArgumentException.class, () -> images.image(texture(0)));
            verify(resource).open();

            final var pixels = mock(NativeImage.class);
            when(pixels.getWidth()).thenReturn(16);
            when(pixels.getHeight()).thenReturn(12);
            when(resource.source()).thenReturn(mock(PackResources.class));
            doAnswer(_ -> new ByteArrayInputStream(PNG_SIGNATURE)).when(resource).open();
            decoder.when(() -> NativeImage.read(any(InputStream.class))).thenReturn(pixels);
            final var restored = images.image(texture(0));
            assertNotNull(restored);
            assertEquals(16, restored.width());
            assertEquals(12, restored.height());
        }
    }

    @Test
    void absentAuthoredImagesDrawTheNativeMissingTextureInsteadOfFailingTheScene() throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var placeholder = mock(Resource.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.empty());
        when(resources.getResource(Identifier.parse(MISSING_TEXTURE))).thenReturn(Optional.of(placeholder));
        when(placeholder.source()).thenReturn(mock(PackResources.class));
        when(placeholder.open()).thenAnswer(_ -> new ByteArrayInputStream(PNG_SIGNATURE));
        final var pixels = mock(NativeImage.class);
        when(pixels.getWidth()).thenReturn(16);
        when(pixels.getHeight()).thenReturn(16);
        try (final var singleton = mockStatic(Minecraft.class);
             final var decoder = mockStatic(NativeImage.class);
             final var images = new NativeUiImages()) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            decoder.when(() -> NativeImage.read(any(InputStream.class))).thenReturn(pixels);
            final JsonObject properties = new JsonObject();
            properties.addProperty("texture", texture(1));
            final var icon = new NativeUiScene.Node("icon", "image", properties, List.of(), Integer.MIN_VALUE);
            final var image = images.image(icon);
            assertNotNull(image);
            assertEquals(Identifier.parse(MISSING_TEXTURE), image.id());
            assertEquals(texture(1), images.missing());
            assertTrue(images.failed());
        }
    }

    @ParameterizedTest
    @CsvSource({"8192,8192", "16385,1"})
    void decodedImagesKeepThePixelBudgetAndDimensionBound(final int width, final int height) throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var resource = mock(Resource.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.of(resource));
        when(resource.source()).thenReturn(mock(PackResources.class));
        when(resource.open()).thenAnswer(_ -> new ByteArrayInputStream(PNG_SIGNATURE));
        final var pixels = mock(NativeImage.class);
        when(pixels.getWidth()).thenReturn(width);
        when(pixels.getHeight()).thenReturn(height);
        try (final var singleton = mockStatic(Minecraft.class);
             final var decoder = mockStatic(NativeImage.class);
             final var images = new NativeUiImages()) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            decoder.when(() -> NativeImage.read(any(InputStream.class))).thenReturn(pixels);
            assertThrows(IllegalArgumentException.class, () -> images.image(texture(0)));
            assertTrue(images.failed());
            verify(pixels).close();
        }
    }

    @Test
    void decodesJpegBytesStoredUnderAPngPathInsteadOfFailingTheScene() throws Exception {
        final var image = new BufferedImage(5, 3, BufferedImage.TYPE_INT_RGB);
        final var encoded = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, "jpg", encoded));
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var resource = mock(Resource.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(game.getTextureManager()).thenReturn(mock(TextureManager.class));
        when(resources.getResource(any())).thenReturn(Optional.of(resource));
        when(resource.source()).thenReturn(mock(PackResources.class));
        when(resource.open()).thenAnswer(_ -> new ByteArrayInputStream(encoded.toByteArray()));
        try (final var singleton = mockStatic(Minecraft.class);
             final var decoder = mockStatic(NativeImage.class);
             final var images = new NativeUiImages()) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            final var decoded = images.image(texture(0));
            assertEquals(5, decoded.width());
            assertEquals(3, decoded.height());
            assertFalse(images.failed());
            decoder.verify(() -> NativeImage.read(any(InputStream.class)), never());
        }
    }

    @Test
    void sharedPackCacheReusesMetadataAcrossScreenOpensUntilReloadOrSourceChange() throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var resource = mock(Resource.class);
        final var originalSource = mock(PackResources.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.of(resource));
        when(resource.source()).thenReturn(originalSource);
        when(resource.open()).thenAnswer(_ -> new ByteArrayInputStream(PNG_SIGNATURE));
        final var pixels = mock(NativeImage.class);
        when(pixels.getWidth()).thenReturn(24);
        when(pixels.getHeight()).thenReturn(24);
        NativeUiImages.clearPackCache();
        try (final var singleton = mockStatic(Minecraft.class);
             final var decoder = mockStatic(NativeImage.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            decoder.when(() -> NativeImage.read(any(InputStream.class))).thenReturn(pixels);
            final NativeUiImages.Image first;
            try (final var screenA = NativeUiImages.withSharedPackCache()) {
                first = screenA.image(texture(0));
            }
            try (final var screenB = NativeUiImages.withSharedPackCache()) {
                assertSame(first, screenB.image(texture(0)));
                verify(resource, times(1)).open();

                NativeUiImages.clearPackCache();
                final var afterReload = screenB.image(texture(0));
                assertNotSame(first, afterReload);
                verify(resource, times(2)).open();

                final var newSource = mock(PackResources.class);
                when(resource.source()).thenReturn(newSource);
                final var afterPackChange = screenB.image(texture(0));
                assertSame(newSource, afterPackChange.source());
                verify(resource, times(3)).open();
            }
        } finally {
            NativeUiImages.clearPackCache();
        }
    }

    private static String texture(final int index) {
        return "viabedrock:textures/server_ui/icon_" + index + ".png";
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

final class NativeUiImagesTest {
    @Test
    void evictsOldMetadataWithoutFailingLaterIconsAndRefreshesChangedPackSources() throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var resource = mock(Resource.class);
        final var originalSource = mock(PackResources.class);
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.of(resource));
        when(resource.source()).thenReturn(originalSource);
        when(resource.open()).thenAnswer(_ -> new ByteArrayInputStream(new byte[0]));
        final var pixels = mock(NativeImage.class);
        when(pixels.getWidth()).thenReturn(16);
        when(pixels.getHeight()).thenReturn(12);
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
            assertEquals(16, replacement.width());
            assertEquals(12, replacement.height());
            verify(resource, times(259)).open();
        }
    }

    private static String texture(final int index) {
        return "viabedrock:textures/server_ui/icon_" + index + ".png";
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.raphimc.viabedrock.api.resourcepack.ui.JsonUiProgram;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LocatorBarImagesTest {

    @Test
    void bundledNativeImagesDrawTheBarWithoutAnAcceptedPack() throws Exception {
        // Native 1.26.60.5 ships locator_bg as a 12-by-5 nine-slice image and 7-by-4 height arrows.
        assertSize(LocatorBarImages.BACKGROUND, 12, 5);
        assertSize("textures/ui/locator_arrow_up", 7, 4);
        assertSize("textures/ui/locator_arrow_down", 7, 4);
    }

    @Test
    void missingDefaultDotKeepsMarkersHiddenEvenWithBothArrows() {
        final var images = spy(new LocatorBarImages());
        final var loaded = new LocatorBarImages.Image(Identifier.parse("test:locator"), 1, 1, new Object());
        doReturn(loaded).when(images).image(any());
        assertTrue(images.hasMarkerTextures());

        doReturn(null).when(images).image("textures/ui/locator_bar_dot_3");
        assertFalse(images.hasMarkerTextures());
    }

    @Test
    void unresolvedWaypointTextureNamesDoNotGrowTheFailureCacheWithoutBound() throws Exception {
        final var game = mock(Minecraft.class);
        final var resources = mock(ResourceManager.class);
        final var broken = mock(Resource.class);
        final var brokenId = Identifier.parse(JsonUiProgram.textureId("textures/ui/fixture_broken"));
        when(game.getResourceManager()).thenReturn(resources);
        when(resources.getResource(any())).thenReturn(Optional.empty());
        when(resources.getResource(brokenId)).thenReturn(Optional.of(broken));
        when(broken.source()).thenReturn(mock(PackResources.class));
        when(broken.open()).thenThrow(new IOException("Corrupt fixture texture"));
        final var addon = mock(ViaFabricPlusBedrock.class);
        when(addon.logger()).thenReturn(mock(Logger.class));
        try (final var singleton = mockStatic(Minecraft.class);
             final var entrypoint = mockStatic(ViaFabricPlusBedrock.class)) {
            singleton.when(Minecraft::getInstance).thenReturn(game);
            entrypoint.when(ViaFabricPlusBedrock::impl).thenReturn(addon);
            final var images = new LocatorBarImages();
            assertNull(images.image("textures/ui/fixture_broken"));
            assertNull(images.image("textures/ui/fixture_broken"));
            verify(broken, times(1)).open();
            // A server can name any number of waypoint textures that neither a pack nor the add-on provides.
            for (int i = 0; i < 256; i++) assertNull(images.image("textures/ui/fixture_missing_" + i));
            assertNull(images.image("textures/ui/fixture_broken"));
            verify(broken, times(2)).open();
        }
    }

    private static void assertSize(final String texture, final int width, final int height) throws Exception {
        final byte[] bytes = LocatorBarImages.builtin(Identifier.parse(JsonUiProgram.textureId(texture)));
        assertNotNull(bytes, texture);
        final var image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(width, image.getWidth(), texture);
        assertEquals(height, image.getHeight(), texture);
    }
}

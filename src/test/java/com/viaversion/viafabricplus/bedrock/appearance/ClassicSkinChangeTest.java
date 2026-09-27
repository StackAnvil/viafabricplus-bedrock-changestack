/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore.Appearance;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore.Selection;
import io.netty.buffer.Unpooled;
import java.awt.image.BufferedImage;
import java.util.UUID;
import net.raphimc.viabedrock.protocol.storage.PlayerListStorage;
import net.raphimc.viabedrock.protocol.types.model.SkinType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ClassicSkinChangeTest {

    @Test
    void serializesImportedSkinAndCapeForLiveChange() {
        final BufferedImage skinImage = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        final BufferedImage capeImage = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        skinImage.setRGB(1, 2, 0xFF1A2B3C);
        capeImage.setRGB(3, 4, 0xFF4D5E6F);
        final Appearance appearance = new Appearance(Selection.CUSTOM, true, skinImage, capeImage, "skin", "cape");

        final var skin = ClassicSkinChange.skinData(appearance, "{}");
        final var bytes = Unpooled.buffer();
        try {
            new SkinType().write(bytes, skin);
            final var decoded = new SkinType().read(bytes);
            assertEquals(0xFF1A2B3C, decoded.skinData().getRGB(1, 2));
            assertNotNull(decoded.capeData());
            assertEquals(0xFF4D5E6F, decoded.capeData().getRGB(3, 4));
            assertTrue(decoded.capeOnClassic());
            assertFalse(decoded.persona());
            assertTrue(decoded.animations().isEmpty());
            assertEquals(0, bytes.readableBytes());
        } finally {
            bytes.release();
        }
    }

    @Test
    void omitsCapeAfterItIsRemoved() {
        final Appearance appearance = new Appearance(Selection.STEVE, false,
            new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), null, "skin", "");

        final var skin = ClassicSkinChange.skinData(appearance, "{}");
        assertFalse(skin.capeOnClassic());
        assertNull(skin.capeData());
        assertFalse(skin.persona());
    }

    @Test
    void usesBedrockPlayerListUuidForTheLocalActor() {
        final PlayerListStorage players = new PlayerListStorage();
        final UUID local = UUID.randomUUID();
        players.addPlayer(UUID.randomUUID(), 12L, "");
        players.addPlayer(local, 34L, "");

        assertEquals(local, ClassicSkinChange.bedrockPlayerUuid(players, 34L));
        assertNull(ClassicSkinChange.bedrockPlayerUuid(players, 56L));
    }
}

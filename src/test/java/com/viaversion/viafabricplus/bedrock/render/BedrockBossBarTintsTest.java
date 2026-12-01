/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.List;
import java.util.UUID;
import net.raphimc.viabedrock.api.model.NativeBossBarTints;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

final class BedrockBossBarTintsTest {
    private static final UUID DRAGON = new UUID(1, 2);
    private static final UUID WITHER = new UUID(3, 4);

    @AfterEach
    void clear() {
        BedrockBossBarTints.clear();
    }

    @Test
    void aSnapshotReplacesBarsTheServerNoLongerShows() {
        BedrockBossBarTints.accept(new NativeBossBarTints(List.of(
            new NativeBossBarTints.Bar(DRAGON, 0xFF00FF), new NativeBossBarTints.Bar(WITHER, 0x663399))));
        BedrockBossBarTints.accept(new NativeBossBarTints(List.of(new NativeBossBarTints.Bar(WITHER, 0x663399))));

        assertNull(BedrockBossBarTints.argb(DRAGON));
        assertEquals(0xFF663399, BedrockBossBarTints.argb(WITHER));
    }

    @Test
    void disconnectReturnsBarsToJavaColors() {
        BedrockBossBarTints.accept(new NativeBossBarTints(List.of(new NativeBossBarTints.Bar(DRAGON, 0xFF00FF))));
        BedrockBossBarTints.clear();

        assertNull(BedrockBossBarTints.argb(DRAGON));
    }
}

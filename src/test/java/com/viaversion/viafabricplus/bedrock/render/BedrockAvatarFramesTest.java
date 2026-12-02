/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockAvatarFramesTest {
    @Test
    void batchedAvatarsFinishInExtractionOrderAndARepeatedAvatarPreparesAfterItsFirstFrame() {
        final List<String> events = new ArrayList<>();
        final UUID first = new UUID(0, 1), second = new UUID(0, 2);
        BedrockAvatarFrames.begin();
        try {
            frame(events, first, "first");
            frame(events, second, "second");
            frame(events, first, "first again");
            assertEquals(List.of("prepare first", "prepare second"), events);
        } finally {
            BedrockAvatarFrames.end(null, () -> null);
        }
        assertEquals(List.of("prepare first", "prepare second", "finish first", "finish second",
                "prepare first again", "finish first again"), events);
    }

    private static void frame(final List<String> events, final UUID avatar, final String name) {
        BedrockAvatarFrames.pose(avatar, () -> {
            events.add("prepare " + name);
            return new BedrockPlayerSkins.PendingPose(Map.of());
        }, _ -> events.add("finish " + name));
    }
}

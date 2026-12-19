/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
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

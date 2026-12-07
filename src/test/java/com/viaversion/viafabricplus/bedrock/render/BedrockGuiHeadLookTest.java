/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.google.gson.JsonParser;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPlayerCamera;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockGuiHeadLookTest {
    @Test
    void inventoryPreviewHeadTurnsByNativeCursorAngle() {
        // Native 1.26.60.5 sets the actor and head yaw to 40 atan(dx / 40) and the body yaw to 20 atan(dx / 40).
        // Paired captures with the cursor 20, 40 and 80 units right of the preview match a head turned 18.5, 31.4
        // and 44.3 degrees, so the look query adds only the head's turn relative to the body.
        final var properties = JsonParser.parseString("{\"property_bag\":{\"#look_at_cursor\":true}}").getAsJsonObject();
        final var control = new NativeUiLayout.Rect(40, 40, 40, 60);
        for (final float offset : new float[] {20, 40, 80, -20}) {
            final var camera = NativeUiPlayerCamera.resolve(control, new NativeUiLayout.Rect(0, 0, 400, 300), 0,
                    properties, new NativeUiPlayerCamera.Cursor(60 + offset, 70),
                    new NativeUiPlayerCamera.Rotation(0, 0, 0, 0, 0, 0), false, false, false);
            final var state = new AvatarRenderState();
            final Map<String, Object> queries = new HashMap<>();
            try (final var context = new BedrockGuiActorContext(UUID.randomUUID(), UUID.randomUUID())) {
                context.pose(camera.pitch(), camera.yaw(), camera.bodyYaw(), camera.headYaw(), camera.modelTransform());
                context.scoped(() -> {
                    BedrockGuiActorContext.extracted(state);
                    BedrockPlayerSkins.lookQueries(queries, state);
                    return null;
                });
            }
            final float angle = (float) Math.atan(-offset / 40F);
            assertEquals(angle * 20F, (float) queries.get("target_y_rotation"), 1e-4F);
            assertEquals(angle * 40F, state.bodyRot + (float) queries.get("target_y_rotation"), 1e-4F);
        }
    }
}

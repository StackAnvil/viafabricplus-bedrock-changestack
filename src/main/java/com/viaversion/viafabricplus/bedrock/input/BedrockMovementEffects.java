/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.raphimc.viabedrock.api.model.MovementEffectTimeline;

public final class BedrockMovementEffects {
    private static final MovementEffectTimeline TIMELINE = new MovementEffectTimeline();

    private BedrockMovementEffects() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(MovementEffectPayload.TYPE, MovementEffectPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(MovementEffectPayload.TYPE,
                (payload, context) -> {
                    if (context.client().getConnection() == listener) {
                        TIMELINE.accept(payload.effect());
                    }
                }));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> TIMELINE.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != null) {
                TIMELINE.retainEntities(id -> client.level.getEntity(id) != null);
            }
        });
    }

    public static long completeFrame() {
        return TIMELINE.completeFrame();
    }

    public static boolean hasGlideBoost(final int entityId) {
        return TIMELINE.hasGlideBoost(entityId);
    }
}

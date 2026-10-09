/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.npc;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiSceneScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.raphimc.viabedrock.api.model.NativeNpcDialogueMessage;

/** Bind every scene and queued callback to the listener that received it, on direct and proxy routes. */
public final class BedrockNativeNpcs {
    private static BedrockNpcController active;

    private BedrockNativeNpcs() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeNpcDialoguePayload.TYPE, NativeNpcDialoguePayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(NativeNpcDialoguePayload.TYPE,
                (payload, context) -> accept(listener.getConnection(), payload.message())));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            if (active != null && active.ownedBy(listener.getConnection())) {
                active.retire();
                active = null;
            }
        });
    }

    static boolean current(final BedrockNpcController controller) { return active == controller; }

    static boolean connected(final Connection owner) {
        final var listener = Minecraft.getInstance().getConnection();
        return listener != null && listener.getConnection() == owner && owner.isConnected();
    }

    static void accept(final Connection owner, final NativeNpcDialogueMessage message) {
        final var client = Minecraft.getInstance();
        client.execute(() -> {
            if (!connected(owner)) return;
            if (message.scene() == null) {
                if (active == null || !active.ownedBy(owner) || !active.identifier().equals(message.responseIdentifier())) return;
                final var previous = active;
                previous.retire();
                active = null;
                if (client.gui.screen() instanceof NativeUiSceneScreen screen && screen.controlledBy(previous))
                    client.setScreenAndShow(null);
                return;
            }
            final BedrockNpcController next;
            try {
                next = new BedrockNpcController(owner, BedrockNpcScene.parse(message));
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().error("Invalid native NPC scene", error);
                return;
            }
            if (active != null) active.retire();
            active = next;
            try {
                client.setScreenAndShow(new NativeUiSceneScreen(next));
            } catch (final RuntimeException error) {
                next.failed(error);
            }
        });
    }
}

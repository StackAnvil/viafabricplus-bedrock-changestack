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
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.raphimc.viabedrock.api.model.NativeNpcDialogueMessage;

/** Bind every scene and queued callback to the listener that received it, on direct and proxy routes. */
public final class BedrockNativeNpcs {
    private static BedrockNpcController active;

    private BedrockNativeNpcs() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeNpcDialoguePayload.TYPE, NativeNpcDialoguePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NativeNpcEditorPayload.TYPE, NativeNpcEditorPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(NativeNpcEditorPayload.TYPE,
                (payload, context) -> accept(listener, payload.message())));
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(NativeNpcDialoguePayload.TYPE,
                (payload, context) -> accept(listener, payload.message())));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> disconnected(listener));
    }

    static boolean current(final BedrockNpcController controller) { return active == controller; }

    static boolean connected(final ClientPacketListener owner) {
        final var listener = Minecraft.getInstance().getConnection();
        return owner != null && listener == owner && owner.getConnection().isConnected();
    }

    static void disconnected(final ClientPacketListener owner) {
        if (active != null && active.ownedBy(owner)) close(active);
    }

    static void close(final BedrockNpcController controller) {
        if (active != controller) return;
        controller.retire();
        active = null;
        closeOwnedScreen(controller);
    }

    private static void closeOwnedScreen(final BedrockNpcController controller) {
        final var client = Minecraft.getInstance();
        if (controller != null && client.gui.screen() instanceof NativeUiSceneScreen screen && screen.controlledBy(controller))
            client.setScreenAndShow(null);
    }

    static void accept(final ClientPacketListener owner, final NativeNpcDialogueMessage message) {
        final var client = Minecraft.getInstance();
        client.execute(() -> {
            if (!connected(owner)) return;
            if (message.scene() == null) {
                if (active == null || !active.ownedBy(owner) || !active.identifier().equals(message.responseIdentifier())) return;
                close(active);
                return;
            }
            // A replacement invalidates the old response identity even when the new scene is rejected.
            final var previous = active;
            if (previous != null) previous.retire();
            active = null;
            final BedrockNpcController next;
            try {
                next = new BedrockNpcController(owner, BedrockNpcScene.parse(message));
            } catch (final RuntimeException error) {
                closeOwnedScreen(previous);
                BedrockNpcController.reject(owner, message.responseIdentifier());
                ViaFabricPlusBedrock.impl().logger().error("Invalid native NPC scene", error);
                return;
            }
            active = next;
            try {
                client.setScreenAndShow(new NativeUiSceneScreen(next));
            } catch (final RuntimeException error) {
                next.failed(error);
            }
        });
    }
}

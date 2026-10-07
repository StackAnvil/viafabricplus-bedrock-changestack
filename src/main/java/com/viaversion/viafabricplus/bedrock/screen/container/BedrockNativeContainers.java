/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viaversion.libs.gson.JsonParser;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.Connection;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.raphimc.viabedrock.api.model.NativeContainerMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.ContainerUi;

/** Accepts presentation only after Java opened the exact menu; never queues it for a later menu. */
public final class BedrockNativeContainers {
    private static final NativeContainerSession<Connection, ChestMenu> SESSION = new NativeContainerSession<>();
    private static AbstractContainerMenu replacing;

    private BedrockNativeContainers() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeContainerPayload.TYPE, NativeContainerPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) -> ClientPlayNetworking.registerReceiver(
            NativeContainerPayload.TYPE, (payload, context) -> accept(listener.getConnection(), payload.message())));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> SESSION.clear());
    }

    static void accept(final Connection owner, final NativeContainerMessage message) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (!connected(owner) || client.player == null || !(client.player.containerMenu instanceof ChestMenu menu)
                || !(client.gui.screen() instanceof AbstractContainerScreen<?> ordinary) || ordinary.getMenu() != menu
                || menu.getRowCount() != (message.kind() == ContainerUi.Kind.CHEST_3_ROWS ? 3 : 6)
                || !SESSION.accept(owner, menu, menu.containerId, message.menuId(), message.sequence())) return;
            try {
                final var program = JsonParser.parseString(message.program()).getAsJsonObject();
                if (!program.get("condition_title").getAsString().equals(message.conditionTitle()))
                    throw new IllegalArgumentException("Native inventory condition identity differs");
                final var screen = new BedrockNativeContainerScreen(owner, menu, client.player.getInventory(),
                    ordinary.getTitle(), ContainerUi.fromProgram(program), message.kind());
                try {
                    screen.prepare(client.font, client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
                    replace(screen);
                } catch (final RuntimeException error) {
                    screen.discard();
                    throw error;
                }
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().warn("Unsupported native inventory presentation; keeping ordinary controls", error);
            }
        });
    }

    private static boolean connected(final Connection owner) {
        final var listener = Minecraft.getInstance().getConnection();
        return listener != null && listener.getConnection() == owner && owner.isConnected();
    }

    static boolean current(final Connection owner, final ChestMenu menu) {
        final Minecraft client = Minecraft.getInstance();
        return connected(owner) && client.player != null && client.player.containerMenu == menu
            && SESSION.current(owner, menu, menu.containerId);
    }

    static void replace(final AbstractContainerScreen<ChestMenu> screen) {
        final Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.containerMenu != screen.getMenu()) return;
        replacing = screen.getMenu();
        try { client.setScreenAndShow(screen); }
        finally { replacing = null; }
    }

    /** Suppress menu teardown only during a presentation swap of the same live menu object. */
    public static boolean replacing(final AbstractContainerMenu menu) { return replacing != null && replacing == menu; }
}

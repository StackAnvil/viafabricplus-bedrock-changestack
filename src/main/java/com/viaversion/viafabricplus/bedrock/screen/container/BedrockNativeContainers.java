/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viaversion.libs.gson.JsonParser;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
    private static final NativeContainerPresentationController<Connection, ChestMenu, Presentation>
            PRESENTATIONS = new NativeContainerPresentationController<>();
    private static AbstractContainerMenu replacing;
    private static long ticks;

    private record Presentation(
            Connection owner,
            ChestMenu menu,
            net.minecraft.network.chat.Component title,
            NativeContainerMessage message,
            ContainerUi program,
            boolean nativeActions) {}

    private BedrockNativeContainers() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeContainerPayload.TYPE, NativeContainerPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(NativeContainerCurrentPayload.TYPE, NativeContainerCurrentPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(NativeContainerStatusPayload.TYPE, NativeContainerStatusPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(NativeContainerActionPayload.TYPE, NativeContainerActionPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register(
                (listener, client) ->
                        ClientPlayNetworking.registerReceiver(
                                NativeContainerPayload.TYPE,
                                (payload, context) ->
                                        accept(
                                                listener.getConnection(),
                                                payload.message(),
                                                false)));
        ClientPlayConnectionEvents.INIT.register(
                (listener, client) ->
                        ClientPlayNetworking.registerReceiver(
                                NativeContainerCurrentPayload.TYPE,
                                (payload, context) ->
                                        accept(listener.getConnection(), payload.message(), true)));
        ClientPlayConnectionEvents.INIT.register(
                (listener, client) ->
                        ClientPlayNetworking.registerReceiver(
                                NativeContainerStatusPayload.TYPE,
                                (payload, context) ->
                                        client.execute(
                                                () -> {
                                                    if (client.gui.screen()
                                                            instanceof
                                                            BedrockNativeContainerScreen screen)
                                                        screen.activationResult(
                                                                listener.getConnection(),
                                                                payload.status());
                                                })));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> PRESENTATIONS.clear());
        ClientTickEvents.END_CLIENT_TICK.register(
                client -> {
                    ticks++;
                    final var listener = client.getConnection();
                    final var menu =
                            client.player != null
                                            && client.player.containerMenu
                                                    instanceof ChestMenu chest
                                    ? chest
                                    : null;
                    PRESENTATIONS.tick(
                            listener == null ? null : listener.getConnection(),
                            menu,
                            menu == null ? -1 : menu.containerId,
                            ticks);
                });
    }

    static void accept(
            final Connection owner,
            final NativeContainerMessage message,
            final boolean nativeActions) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(
                () -> {
                    if (!connected(owner)
                            || client.player == null
                            || !(client.player.containerMenu instanceof ChestMenu menu)
                            || !(client.gui.screen() instanceof AbstractContainerScreen<?> ordinary)
                            || ordinary.getMenu() != menu
                            || menu.getRowCount()
                                    != (message.kind() == ContainerUi.Kind.CHEST_3_ROWS ? 3 : 6)
                            || !PRESENTATIONS.claim(
                                    owner,
                                    menu,
                                    menu.containerId,
                                    message.menuId(),
                                    message.sequence())) return;
                    try {
                        final var program =
                                JsonParser.parseString(message.program()).getAsJsonObject();
                        if (program.has("native_actions") != nativeActions
                                || nativeActions && !program.get("native_actions").getAsBoolean())
                            throw new IllegalArgumentException(
                                    "Native inventory action capability differs");
                        if (!program.get("condition_title")
                                .getAsString()
                                .equals(message.conditionTitle()))
                            throw new IllegalArgumentException(
                                    "Native inventory condition identity differs");
                        final var presentation =
                                new Presentation(
                                        owner,
                                        menu,
                                        ordinary.getTitle(),
                                        message,
                                        ContainerUi.fromProgram(program),
                                        nativeActions);
                        final boolean awaiting =
                                nativeActions
                                        && program.has("awaiting_contents")
                                        && program.get("awaiting_contents").getAsBoolean();
                        final var ready =
                                PRESENTATIONS.offer(
                                        owner,
                                        menu,
                                        menu.containerId,
                                        message.sequence(),
                                        awaiting,
                                        ticks,
                                        presentation);
                        if (ready != null) present(ready);
                    } catch (final RuntimeException error) {
                        ViaFabricPlusBedrock.impl()
                                .logger()
                                .warn(
                                        "Unsupported native inventory presentation; keeping"
                                                + " ordinary controls",
                                        error);
                    }
                });
    }

    /** Called after vanilla applied a real content packet on the client thread. */
    public static void contents(final Connection owner, final int menuId) {
        final Minecraft client = Minecraft.getInstance();
        if (!connected(owner)
                || client.player == null
                || !(client.player.containerMenu instanceof ChestMenu menu)
                || menu.containerId != menuId) return;
        final var presentation = PRESENTATIONS.contents(owner, menu, menuId, ticks);
        if (presentation != null) present(presentation);
    }

    private static void present(final Presentation presentation) {
        final Minecraft client = Minecraft.getInstance();
        if (!current(presentation.owner, presentation.menu)
                || !(client.gui.screen() instanceof AbstractContainerScreen<?> ordinary)
                || ordinary.getMenu() != presentation.menu) return;
        final var screen =
                new BedrockNativeContainerScreen(
                        presentation.owner,
                        presentation.menu,
                        client.player.getInventory(),
                        presentation.title,
                        presentation.program,
                        presentation.message.kind(),
                        presentation.nativeActions,
                        presentation.message.sequence());
        try {
            screen.prepare(
                    client.font,
                    client.getWindow().getGuiScaledWidth(),
                    client.getWindow().getGuiScaledHeight());
            replace(screen);
            screen.activate();
        } catch (final RuntimeException error) {
            failedPresentation(screen, error);
        }
    }

    static void failedPresentation(
            final BedrockNativeContainerScreen screen, final RuntimeException error) {
        if (Minecraft.getInstance().gui.screen() == screen) {
            screen.fallback(error);
        } else {
            screen.discard();
            ViaFabricPlusBedrock.impl()
                    .logger()
                    .warn(
                            "Unsupported native inventory presentation; keeping ordinary controls",
                            error);
        }
    }

    private static boolean connected(final Connection owner) {
        final var listener = Minecraft.getInstance().getConnection();
        return listener != null && listener.getConnection() == owner && owner.isConnected();
    }

    static boolean current(final Connection owner, final ChestMenu menu) {
        final Minecraft client = Minecraft.getInstance();
        return connected(owner)
                && client.player != null
                && client.player.containerMenu == menu
                && PRESENTATIONS.current(owner, menu, menu.containerId);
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

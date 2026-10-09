/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.Connection;
import net.raphimc.viabedrock.api.model.NativeHudMessage;

/** Authored title factories share native layout, image and font rendering with server forms. */
public final class BedrockHudTitles {
    private static NativeUiScene scene;
    private static NativeUiImages images;
    private static NativeUiRenderer renderer;
    private static NativeUiAnimations animations;
    private static Object resourceManager;
    private static int elapsed, lifetime;
    private static long generation;
    private BedrockHudTitles() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeHudPayload.TYPE, NativeHudPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(NativeHudPayload.TYPE,
                (payload, context) -> accept(listener.getConnection(), payload.message())));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            generation++;
            clear();
        });
    }

    private static void accept(final Connection owner, final NativeHudMessage message) {
        final long received = generation;
        final var client = Minecraft.getInstance();
        client.execute(() -> {
            if (received != generation || client.getConnection() == null
                    || client.getConnection().getConnection() != owner || !owner.isConnected()) return;
            if (message.scene().isEmpty()) { clear(); return; }
            if (!message.restart() && (scene == null || elapsed >= lifetime)) return;
            try {
                final var next = NativeUiScene.parse(message.scene(), Set.of());
                if (message.restart()) elapsed = 0;
                scene = next;
                lifetime = message.ticks();
                animations = new NativeUiAnimations();
                if (renderer != null) renderer.reset();
                client.gui.hud.clearTitles();
            } catch (RuntimeException invalid) {
                clear();
                ViaFabricPlusBedrock.impl().logger().warn("Could not display native HUD title", invalid);
            }
        });
    }

    public static void tick() {
        if (scene != null && ++elapsed >= lifetime) clear();
    }

    public static boolean draw(final GuiGraphicsExtractor graphics, final DeltaTracker delta) {
        if (scene == null || lifetime == 0) return false;
        final var client = Minecraft.getInstance();
        try {
            if (renderer == null || resourceManager != client.getResourceManager()) {
                closeResources();
                resourceManager = client.getResourceManager();
                images = new NativeUiImages();
                renderer = new NativeUiRenderer(client.font, images);
            }
            final var viewport = NativeUiViewport.current();
            final var layout = new NativeUiLayout(renderer).layout(scene.root(), viewport.width(), viewport.height(), Map.of());
            final long now = (long) ((elapsed + delta.getGameTimeDeltaPartialTick(false)) * 50_000_000D);
            final var draws = NativeUiPresentation.draws(layout, _ -> false, node -> animations.opacityAt(node, now));
            draws.sort(Comparator.comparingDouble(draw -> draw.box().layer()));
            graphics.pose().pushMatrix();
            try {
                graphics.pose().scale(viewport.renderScale(), viewport.renderScale());
                for (final var draw : draws) {
                    final var clip = draw.box().clip();
                    graphics.enableScissor(Math.round(clip.x()), Math.round(clip.y()),
                            Math.round(clip.x() + clip.width()), Math.round(clip.y() + clip.height()));
                    try { renderer.draw(graphics, draw); }
                    finally { graphics.disableScissor(); }
                }
            } finally { graphics.pose().popMatrix(); }
            return true;
        } catch (RuntimeException invalid) {
            clear();
            ViaFabricPlusBedrock.impl().logger().warn("Could not render native HUD title", invalid);
            return false;
        }
    }

    private static void closeResources() {
        if (renderer != null) renderer.close();
        if (images != null) images.close();
        renderer = null; images = null; resourceManager = null;
    }
    public static void clear() {
        scene = null; animations = null; elapsed = 0; lifetime = 0;
        closeResources();
    }
}

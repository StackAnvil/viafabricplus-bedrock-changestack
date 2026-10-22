/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.raphimc.viabedrock.api.model.NativeCookingMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.CookingUi;

/** Retains server cooking authority independently of the ordinary screen and its recipe projection. */
final class BedrockNativeCooking {
    private static final NativeCookingPresentationController<ClientPacketListener, AbstractContainerMenu> PRESENTATIONS =
            new NativeCookingPresentationController<>();

    private BedrockNativeCooking() {}

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeCookingPayload.TYPE, NativeCookingPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NativeCookingProgressPayload.TYPE, NativeCookingProgressPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((owner, client) -> {
            PRESENTATIONS.begin(owner);
            ClientPlayNetworking.registerReceiver(NativeCookingPayload.TYPE,
                    (payload, context) -> client.execute(() -> accept(owner, payload.message())));
            ClientPlayNetworking.registerReceiver(NativeCookingProgressPayload.TYPE, (payload, context) -> client.execute(() -> {
                if (!connected(owner) || client.player == null) return;
                final var menu = client.player.containerMenu;
                PRESENTATIONS.progress(owner, menu, menu.containerId, payload.progress());
            }));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((owner, client) -> PRESENTATIONS.clear(owner));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            final var menu = client.player == null ? null : client.player.containerMenu;
            PRESENTATIONS.tick(client.getConnection(), menu, menu == null ? -1 : menu.containerId);
        });
    }

    private static void accept(final ClientPacketListener owner, final NativeCookingMessage message) {
        final var client = Minecraft.getInstance();
        if (!connected(owner) || client.player == null) return;
        final var menu = client.player.containerMenu;
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)
                || screen.getMenu() != menu || !matches(menu, message.view().family())) return;
        try {
            PRESENTATIONS.accept(owner, menu, menu.containerId, message,
                    item -> BedrockCreativeCatalog.toNative(item, client.player.registryAccess()));
        } catch (final RuntimeException unsupported) {
            ViaFabricPlusBedrock.impl().logger().warn("Unsupported native cooking presentation; retaining ordinary controls", unsupported);
        }
    }

    static boolean matches(final AbstractContainerMenu menu, final CookingUi.Family family) {
        if (menu == null || menu.slots.size() != 39) return false;
        return switch (family) {
            case FURNACE -> menu instanceof FurnaceMenu;
            case BLAST_FURNACE -> menu instanceof BlastFurnaceMenu;
            case SMOKER -> menu instanceof SmokerMenu;
        };
    }

    private static boolean connected(final ClientPacketListener owner) {
        return owner != null && Minecraft.getInstance().getConnection() == owner && owner.getConnection().isConnected();
    }
}

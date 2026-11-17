/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ServerboundConfigurationChannelEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.resourcepack.NativeResourcePayloadPack;

/**
 * Requests ViaBedrock's native resource payload pack. Registering the configuration channel asks for the pack; the
 * server registering it back confirms that it sends the pack, which may exceed Java's server pack download cap.
 */
public final class BedrockNativeResourceTransport {

    private static volatile boolean uncapped;

    private BedrockNativeResourceTransport() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundConfiguration().register(Request.TYPE, Request.CODEC);
        ClientConfigurationNetworking.registerGlobalReceiver(Request.TYPE, (payload, context) -> { });
        ServerboundConfigurationChannelEvents.REGISTER.register((listener, sender, client, channels) -> {
            if (channels.contains(Request.TYPE.id())) {
                uncapped = true;
            }
        });
        ClientConfigurationConnectionEvents.INIT.register((listener, client) -> uncapped = false);
        ClientConfigurationConnectionEvents.DISCONNECT.register((listener, client) -> uncapped = false);
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> uncapped = false);
    }

    /** Java's server pack download cap, lifted while connected to a server that sends the native payload pack. */
    public static int maxPackSize(final int vanilla) {
        return uncapped ? Integer.MAX_VALUE : vanilla;
    }

    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.parse(NativeResourcePayloadPack.CHANNEL));
        public static final StreamCodec<FriendlyByteBuf, Request> CODEC = StreamCodec.unit(new Request());

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

}

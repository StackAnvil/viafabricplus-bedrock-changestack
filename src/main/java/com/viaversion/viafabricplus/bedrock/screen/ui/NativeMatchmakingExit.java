/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeHudPayload.Kind;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.protocol.packet.MatchmakingPackets;

/**
 * Exits the matchmaking queue from the native popup. Its keyboard hint shows F4, so F4 is the default key. F3+F4 stays
 * Java's game mode switcher.
 */
public final class NativeMatchmakingExit {
    public static final KeyMapping KEY = new KeyMapping("key.viafabricplus-bedrock.matchmaking_exit", InputConstants.KEY_F4,
            KeyMapping.Category.MULTIPLAYER);

    private NativeMatchmakingExit() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
    }

    static void tick() {
        while (KEY.consumeClick()) {
            if (BedrockHudOverlays.shown(Kind.MATCHMAKING) && !InputConstants.isKeyDown(InputConstants.KEY_F3)
                    && ClientPlayNetworking.canSend(Payload.TYPE)) ClientPlayNetworking.send(Payload.INSTANCE);
        }
    }

    public record Payload() implements CustomPacketPayload {
        static final Payload INSTANCE = new Payload();
        public static final Type<Payload> TYPE = new Type<>(Identifier.parse(MatchmakingPackets.EXIT_CHANNEL));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.unit(INSTANCE);
        @Override public Type<Payload> type() { return TYPE; }
    }
}

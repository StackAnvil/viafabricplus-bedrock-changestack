/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiSceneScreen;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeFormMessage;

public final class BedrockNativeForms {
    private BedrockNativeForms() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeFormPayload.TYPE, NativeFormPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NativeCustomFormPayload.TYPE, NativeCustomFormPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) -> {
            ClientPlayNetworking.registerReceiver(NativeFormPayload.TYPE,
                (payload, context) -> accept(listener, payload.message()));
            ClientPlayNetworking.registerReceiver(NativeCustomFormPayload.TYPE,
                (payload, context) -> acceptCustom(listener, payload.message()));
        });
    }

    static void acceptCustom(final ClientPacketListener owner, final NativeFormMessage message) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (!current(owner)) return;
            try {
                final BedrockCustomFormState state = new BedrockCustomFormState(message.scene());
                client.setScreenAndShow(new NativeUiSceneScreen(new BedrockFormController(owner, message.formId(), state.scene(), state)));
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not render native custom form; requesting its ordinary controls", error);
                fallback(owner, message.formId());
            }
        });
    }

    static void fallback(final ClientPacketListener owner, final int formId) {
        final CompoundTag result = new CompoundTag();
        result.putBoolean("fallback", true);
        respond(owner, formId, result);
    }

    static void accept(final ClientPacketListener owner, final NativeFormMessage message) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (!current(owner)) return;
            try {
                client.setScreenAndShow(new NativeUiSceneScreen(new BedrockFormController(owner, message.formId(), BedrockFormScene.parse(message.scene()),
                    null, BedrockActionFormText.parse(message.scene()))));
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not render native form; opening its ordinary controls", error);
                try {
                    client.setScreenAndShow(new BedrockFallbackFormScreen(owner, message.formId(), BedrockFormScene.fallback(message.scene())));
                } catch (final RuntimeException invalid) {
                    ViaFabricPlusBedrock.impl().logger().warn("Invalid native form fallback", invalid);
                }
            }
        });
    }

    static boolean current(final ClientPacketListener owner) {
        final var listener = Minecraft.getInstance().getConnection();
        return owner != null && listener == owner && owner.getConnection().isConnected();
    }

    static void respond(final ClientPacketListener owner, final int formId, final int button) {
        if (!current(owner)) return;
        final CompoundTag result = new CompoundTag();
        if (button < 0) result.putBoolean("exit", true);
        else result.putInt("button_id", button);
        respond(owner, formId, result);
    }

    static void respond(final ClientPacketListener owner, final int formId, final CompoundTag result) {
        if (!current(owner)) return;
        owner.send(new ServerboundCustomClickActionPacket(Identifier.fromNamespaceAndPath("viabedrock", "form/" + formId), Optional.of(result)));
    }
}

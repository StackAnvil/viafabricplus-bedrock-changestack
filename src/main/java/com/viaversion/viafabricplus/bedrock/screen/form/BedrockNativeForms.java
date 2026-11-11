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
import net.raphimc.viabedrock.api.resourcepack.ui.ServerFormUi;
import com.viaversion.viaversion.libs.gson.JsonParser;

public final class BedrockNativeForms {
    private BedrockNativeForms() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeFormPayload.TYPE, NativeFormPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NativeCustomFormPayload.TYPE, NativeCustomFormPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NativeProgramFormPayload.TYPE, NativeProgramFormPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) -> {
            ClientPlayNetworking.registerReceiver(NativeFormPayload.TYPE,
                (payload, context) -> accept(listener, payload.message()));
            ClientPlayNetworking.registerReceiver(NativeProgramFormPayload.TYPE,
                (payload, context) -> acceptProgram(listener, payload.message()));
            ClientPlayNetworking.registerReceiver(NativeCustomFormPayload.TYPE,
                (payload, context) -> acceptCustom(listener, payload.message()));
        });
    }

    static String expandProgram(final String source) {
        final var message = JsonParser.parseString(source).getAsJsonObject();
        if (message.get("format").getAsBigDecimal().intValueExact() != 3)
            throw new IllegalArgumentException("Unsupported action form program");
        final var program = message.getAsJsonObject("program");
        final var form = program.getAsJsonObject("form");
        if (!"form".equals(form.get("type").getAsString()))
            throw new IllegalArgumentException("Not an action form program");
        final var scene = ServerFormUi.fromProgram(program).resolve(form);
        if (scene == null) throw new IllegalArgumentException("Unsupported action form program");
        return scene.toString();
    }

    static void acceptProgram(final ClientPacketListener owner, final NativeFormMessage message) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (!current(owner)) return;
            try {
                // Expanded scenes are local data, not another network message with the 1 MiB wire bound.
                final String scene = expandProgram(message.scene());
                client.setScreenAndShow(new NativeUiSceneScreen(new BedrockFormController(owner, message.formId(),
                    BedrockFormScene.parse(scene), null, BedrockActionFormText.parse(scene))));
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not render native action form program; requesting its ordinary controls", error);
                fallback(owner, message.formId());
            }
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

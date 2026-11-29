/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockUiContext;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenUpdates;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiImages;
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
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(NativeFormPayload.TYPE,
                (payload, context) -> accept(listener, payload.message())));
    }

    /**
     * Resolves a server form with the confirmed UI program, exactly as the backend resolved it to choose this path.
     * Without that program, the backend opens the ordinary form controls instead.
     */
    static void accept(final ClientPacketListener owner, final NativeFormMessage message) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (!current(owner)) return;
            if (owner instanceof BedrockDeathScreenUpdates.Owner deaths
                    && deaths.bedrockDeathScreens().deferForm(client.player, () -> accept(owner, message))) return;
            final var program = BedrockUiContext.program(message.context());
            if (program == null) {
                fallback(owner, message.formId());
                return;
            }
            try {
                final var resolver = new ServerFormUi(program);
                final var form = JsonParser.parseString(message.form()).getAsJsonObject();
                // Expanded scenes are local data, not another network message with the 1 MiB wire bound.
                final boolean custom = "custom_form".equals(form.get("type").getAsString());
                final var action = custom ? null : new BedrockActionFormSource(resolver, form, NativeUiImages::preload);
                final var scene = custom ? resolver.resolve(form) : action.resolve();
                if (scene == null) throw new IllegalArgumentException("Unsupported native form");
                if (custom) {
                    final BedrockCustomFormState state = new BedrockCustomFormState(resolver, form, scene);
                    client.setScreenAndShow(new NativeUiSceneScreen(new BedrockFormController(owner, message.formId(), state.scene(), state)));
                } else {
                    final String source = scene.toString();
                    client.setScreenAndShow(new NativeUiSceneScreen(new BedrockFormController(owner, message.formId(),
                        BedrockFormScene.parse(source), null, BedrockActionFormText.parse(source), action)));
                }
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not render native form; requesting its ordinary controls", error);
                fallback(owner, message.formId());
            }
        });
    }

    /** Called on the client thread after Java processes the server's clear-dialog packet. */
    public static void clearDialog(final ClientPacketListener owner) {
        if (!current(owner)) return;
        final Minecraft client = Minecraft.getInstance();
        final var screen = client.gui.screen();
        if (screen instanceof NativeUiSceneScreen authored) authored.clearDialog();
        else if (screen instanceof BedrockFallbackFormScreen fallback && fallback.clearDialog(owner))
            client.setScreenAndShow(null);
    }

    static void fallback(final ClientPacketListener owner, final int formId) {
        final CompoundTag result = new CompoundTag();
        result.putBoolean("fallback", true);
        respond(owner, formId, result);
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
        respond(owner, "form/" + formId, result);
    }

    static void respond(final ClientPacketListener owner, final String path, final CompoundTag result) {
        if (!current(owner)) return;
        owner.send(new ServerboundCustomClickActionPacket(Identifier.fromNamespaceAndPath("viabedrock", path), Optional.of(result)));
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockUiContext;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiSceneScreen;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonParser;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.ServerSettingsFormMessage;
import net.raphimc.viabedrock.api.resourcepack.ui.ServerFormUi;

/**
 * Native Bedrock requests the server settings form each time its settings screen opens and shows the form there.
 * The Java options screen takes that role: opening it requests the form, a row opens the form when it arrives, and
 * leaving the form submits it. Closing the options screen without opening the form answers it as closed.
 */
public final class BedrockServerSettings {
    static final Component FALLBACK_TITLE = Component.translatable("screen.viafabricplus.bedrock_server_settings");
    private static Screen settings;
    private static ClientPacketListener owner;
    private static ServerSettingsFormMessage form;
    private static boolean answered;

    private BedrockServerSettings() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ServerSettingsFormPayload.TYPE, ServerSettingsFormPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(ServerSettingsFormPayload.TYPE,
                (payload, context) -> accept(listener, payload.message())));
    }

    /** Requests the form once for each settings screen of a Bedrock world. Later layout passes reuse that request. */
    public static void open(final Screen screen) {
        if (settings == screen) return;
        final Minecraft client = Minecraft.getInstance();
        final ClientPacketListener listener = client.getConnection();
        if (client.level == null || listener == null || !BedrockInputPermissions.isBedrockConnection()) return;
        settings = screen;
        owner = listener;
        form = null;
        answered = false;
        listener.send(new ServerboundCustomClickActionPacket(Identifier.parse(ServerSettingsFormMessage.REQUEST_IDENTIFIER), Optional.empty()));
    }

    /** The row that opens the received form, or null while no unanswered form belongs to this screen. */
    public static Button button(final Screen screen) {
        if (screen != settings || form == null || answered || !BedrockNativeForms.current(owner)) return null;
        return Button.builder(title(form), _ -> show(screen)).width(310).build();
    }

    /** Answers an unopened form when its settings screen closes. */
    public static void close(final Screen screen) {
        if (screen != settings) return;
        if (form != null && !answered) respond(owner, form.formId(), closed());
        settings = null;
        owner = null;
        form = null;
    }

    static void accept(final ClientPacketListener listener, final ServerSettingsFormMessage message) {
        final Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (listener != owner || settings == null || form != null || !BedrockNativeForms.current(listener)) return;
            form = message;
            if (client.gui.screen() == settings) settings.resize(settings.width, settings.height);
        });
    }

    static void show(final Screen screen) {
        if (screen != settings || form == null || answered) return;
        answered = true;
        final Minecraft client = Minecraft.getInstance();
        final var program = BedrockUiContext.program(form.context());
        if (program != null) {
            try {
                final var resolver = new ServerFormUi(program);
                final JsonObject source = JsonParser.parseString(form.form()).getAsJsonObject();
                final var scene = resolver.resolve(source);
                if (scene != null) {
                    final var state = new BedrockCustomFormState(resolver, source, scene);
                    client.gui.setScreen(new NativeUiSceneScreen(
                        BedrockFormController.serverSettings(owner, form.formId(), state, screen)));
                    return;
                }
            } catch (final RuntimeException error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not render native server settings; requesting its ordinary controls", error);
            }
        }
        fallback(owner, form.formId());
    }

    static String path(final int formId) {
        return "server_settings/" + formId;
    }

    static void respond(final ClientPacketListener listener, final int formId, final CompoundTag result) {
        BedrockNativeForms.respond(listener, path(formId), result);
    }

    static void fallback(final ClientPacketListener listener, final int formId) {
        final CompoundTag result = new CompoundTag();
        result.putBoolean("fallback", true);
        respond(listener, formId, result);
    }

    private static CompoundTag closed() {
        final CompoundTag result = new CompoundTag();
        result.putBoolean("closed", true);
        return result;
    }

    private static Component title(final ServerSettingsFormMessage message) {
        try {
            final var title = JsonParser.parseString(message.form()).getAsJsonObject().get("title");
            if (title != null && title.isJsonPrimitive() && !title.getAsString().isBlank()) return Component.literal(title.getAsString());
        } catch (final RuntimeException ignored) {
            // The backend validated this form; an unreadable title keeps the generic label.
        }
        return FALLBACK_TITLE;
    }
}

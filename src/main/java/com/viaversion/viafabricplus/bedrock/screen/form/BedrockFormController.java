/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiController;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Original form identities and typed values, independent of the shared authored-screen renderer. */
final class BedrockFormController implements NativeUiController {
    private final ClientPacketListener owner;
    private final int formId;
    private final BedrockCustomFormState custom;
    private final BedrockActionFormText text;
    private final BedrockActionFormSource action;
    private BedrockFormScene scene;
    private boolean responded;

    BedrockFormController(final ClientPacketListener owner, final int formId, final BedrockFormScene scene,
                          final BedrockCustomFormState custom) {
        this(owner, formId, scene, custom, null);
    }

    BedrockFormController(final ClientPacketListener owner, final int formId, final BedrockFormScene scene,
                          final BedrockCustomFormState custom, final BedrockActionFormText text) {
        this(owner, formId, scene, custom, text, null);
    }

    BedrockFormController(final ClientPacketListener owner, final int formId, final BedrockFormScene scene,
                          final BedrockCustomFormState custom, final BedrockActionFormText text,
                          final BedrockActionFormSource action) {
        if (custom != null && (text != null || action != null)) throw new IllegalArgumentException("Custom forms carry their own inputs");
        this.owner = owner;
        this.formId = formId;
        this.scene = scene;
        this.custom = custom;
        this.text = text;
        this.action = action;
    }

    @Override
    public String title() { return this.scene.fallback().title(); }

    @Override
    public boolean renderHud() { return this.scene.fallback().forceRenderBelow(); }

    @Override
    public NativeUiScene.Node root() { return this.scene.root(); }

    @Override
    public void validateVisibleControls() { this.scene.validateVisibleControls(); }

    @Override
    public void validateResponseControls(final List<NativeUiScene.Node> controls) {
        if (!this.scene.fallback().buttons().isEmpty() && controls.stream().noneMatch(node -> node.action() >= 0))
            throw new IllegalArgumentException("Native form has no usable response controls");
    }

    @Override
    public boolean current() { return BedrockNativeForms.current(this.owner); }

    @Override
    public Inputs inputs() { return this.custom != null ? this.custom : this.text; }

    @Override
    public void refresh() {
        if (this.custom != null) this.scene = this.custom.scene();
        else if (this.action != null) this.scene = this.action.scene();
    }

    @Override
    public boolean refreshRequested() { return this.action != null && this.action.takeChanged(); }

    @Override
    public Activation activate(final NativeUiScene.Node node) {
        if (this.responded) return Activation.STAY;
        if (this.custom == null) {
            if (node.string("command", "").equals("submit")) {
                if (this.text == null) return Activation.STAY;
                this.responded = true;
                BedrockNativeForms.respond(this.owner, this.formId, this.text.response());
                return Activation.CLOSE;
            }
            if (node.properties().has("input")) return Activation.STAY;
            this.respond(node.action());
            return Activation.CLOSE;
        }
        final String command = node.string("command", "");
        if (command.equals("cancel") || node.action() == -1) {
            this.cancel();
            return Activation.CLOSE;
        }
        if (command.equals("submit")) {
            final var response = this.custom.response();
            this.responded = true;
            BedrockNativeForms.respond(this.owner, this.formId, response);
            return Activation.CLOSE;
        }
        if (!node.properties().has("input")) return Activation.STAY;
        final var input = node.properties().getAsJsonObject("input");
        final int index = input.get("index").getAsBigDecimal().intValueExact();
        if (command.equals("expand")) this.custom.expand(index);
        else if (input.has("option")) this.custom.select(index, input.get("option").getAsBigDecimal().intValueExact());
        else if (this.custom.type(index).equals("toggle")) this.custom.toggle(index);
        else if (this.custom.isSlider(index)) this.custom.adjust(index, 1);
        return Activation.STAY;
    }

    @Override
    public boolean clearDialog() {
        this.responded = true;
        return true;
    }

    @Override
    public void cancel() { this.respond(-1); }

    private void respond(final int action) {
        if (this.responded) return;
        this.responded = true;
        BedrockNativeForms.respond(this.owner, this.formId, action);
    }

    @Override
    public void failed(final RuntimeException error) {
        if (this.responded || !this.current()) return;
        ViaFabricPlusBedrock.impl().logger().warn("Could not render native form; requesting its ordinary controls", error);
        this.responded = true;
        final Minecraft client = Minecraft.getInstance();
        if (this.custom == null)
            client.setScreenAndShow(new BedrockFallbackFormScreen(this.owner, this.formId, this.scene.fallback()));
        else {
            BedrockNativeForms.fallback(this.owner, this.formId);
            client.setScreenAndShow(null);
        }
    }
}

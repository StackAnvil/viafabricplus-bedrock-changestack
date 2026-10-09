/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.npc;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiController;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import com.mojang.blaze3d.Blaze3D;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.Connection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;

final class BedrockNpcController implements NativeUiController {
    private final Connection owner;
    private final BedrockNpcConversation conversation;

    BedrockNpcController(final Connection owner, final BedrockNpcScene scene) {
        this.owner = owner;
        this.conversation = new BedrockNpcConversation(scene);
    }

    String identifier() { return this.conversation.scene().identifier(); }
    void retire() { this.conversation.retire(); }
    boolean ownedBy(final Connection owner) { return this.owner == owner; }

    @Override public String title() { return this.conversation.scene().title(); }
    @Override public NativeUiScene.Node root() { return this.conversation.scene().root(); }
    @Override public void validateVisibleControls() { NativeUiScene.validateVisibleControls(this.root(), BedrockNpcScene.RENDERERS); }

    @Override
    public void validateResponseControls(final List<NativeUiScene.Node> controls) {
        // Commands can be hidden or disabled by the authored scene. Escape still sends the exit response.
        for (final var node : controls) if (!node.properties().has("action") && !node.properties().has("url"))
            throw new IllegalArgumentException("Unsupported native NPC interaction");
    }

    @Override
    public boolean current() {
        return this.conversation.current() && BedrockNativeNpcs.current(this) && BedrockNativeNpcs.connected(this.owner);
    }

    @Override
    public Activation activate(final NativeUiScene.Node node) {
        if (!this.current()) return Activation.STAY;
        return this.conversation.activate(node, this::respond, Blaze3D::openUri)
            ? Activation.CLOSE : Activation.STAY;
    }

    @Override
    public void cancel() {
        if (this.current()) this.conversation.cancel(this::respond);
    }

    private void respond(final int action) {
        if (!BedrockNativeNpcs.current(this) || !BedrockNativeNpcs.connected(this.owner)) return;
        respond(this.owner, Identifier.parse(this.identifier()), action);
    }

    static void reject(final Connection owner, final String identifier) {
        final var id = Identifier.tryParse(identifier);
        if (id != null && BedrockNativeNpcs.connected(owner)) respond(owner, id, -1);
    }

    private static void respond(final Connection owner, final Identifier identifier, final int action) {
        final CompoundTag response = new CompoundTag();
        if (action < 0) response.putBoolean("exit", true);
        else response.putInt("button_id", action);
        owner.send(new ServerboundCustomClickActionPacket(identifier, Optional.of(response)));
    }

    @Override
    public void failed(final RuntimeException error) {
        if (!this.current()) return;
        ViaFabricPlusBedrock.impl().logger().error("Native NPC scene could not be rendered", error);
        this.cancel();
        BedrockNativeNpcs.close(this);
    }
}

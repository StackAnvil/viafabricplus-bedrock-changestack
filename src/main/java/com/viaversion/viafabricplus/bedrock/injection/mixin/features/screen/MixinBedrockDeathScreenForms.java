/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenUpdates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server forms presented as Java dialogs wait behind the death screen, as native data-driven forms do. */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class MixinBedrockDeathScreenForms {
    @Inject(method = "handleShowDialog", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
        shift = At.Shift.AFTER), cancellable = true)
    private void deferDialog(final ClientboundShowDialogPacket packet, final CallbackInfo ci) {
        if (!BedrockInputPermissions.isBedrockConnection() || !((Object) this instanceof ClientPacketListener listener)
                || !(listener instanceof BedrockDeathScreenUpdates.Owner owner)) return;
        final var client = Minecraft.getInstance();
        if (owner.bedrockDeathScreens().deferForm(client.player,
                () -> listener.showDialog(packet.dialog(), client.gui.screen()))) ci.cancel();
    }

    @Inject(method = "handleClearDialog", at = @At("TAIL"))
    private void clearDeferredForm(final ClientboundClearDialogPacket packet, final CallbackInfo ci) {
        if ((Object) this instanceof BedrockDeathScreenUpdates.Owner owner) owner.bedrockDeathScreens().clearForm();
    }
}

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

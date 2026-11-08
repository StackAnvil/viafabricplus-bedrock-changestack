/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenUpdates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class MixinBedrockDeathScreenUpdates implements BedrockDeathScreenUpdates.Owner {
    @Unique private final BedrockDeathScreenUpdates bedrockDeathScreens = new BedrockDeathScreenUpdates();

    @Override
    public BedrockDeathScreenUpdates bedrockDeathScreens() { return this.bedrockDeathScreens; }

    @Inject(method = "handlePlayerCombatKill", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
        shift = At.Shift.AFTER), cancellable = true)
    private void updateReason(final ClientboundPlayerCombatKillPacket packet, final CallbackInfo ci) {
        final var client = Minecraft.getInstance();
        final var player = client.player;
        if (!BedrockInputPermissions.isBedrockConnection() || player == null || !player.isDeadOrDying()
                || player.getId() != packet.playerId()) return;
        if (!player.shouldShowDeathScreen()) {
            this.bedrockDeathScreens.respawn((ClientPacketListener) (Object) this, client.getConnection(), player, null);
            ci.cancel();
            return;
        }
        // A dead local player need not remain registered in the world's entity lookup.
        final var incoming = new DeathScreen(packet.message(), client.level.getLevelData().isHardcore(), player);
        if (!this.bedrockDeathScreens.receive((ClientPacketListener) (Object) this,
                client.getConnection(), player, client.gui.screen(), incoming)) {
            client.gui.setScreen(incoming);
        }
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void retireDeathScreen(final CallbackInfo ci) {
        final var client = Minecraft.getInstance();
        this.bedrockDeathScreens.tick(client.getConnection(), client.player, client.gui.screen());
    }
}

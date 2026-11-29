/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.gui.screens.inventory.MinecartCommandBlockEditScreen;
import net.minecraft.world.entity.vehicle.minecart.MinecartCommandBlock;
import net.raphimc.viabedrock.protocol.packet.CommandMinecartPackets;
import net.raphimc.viabedrock.protocol.storage.EntityTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Java never syncs a command block minecart's track output setting, so its editor shows the client default. Bedrock
 * syncs TRACK_COMMAND_OUTPUT and the native editor shows that value. Apply it once when the editor opens, so a resize
 * keeps the player's unsaved choice.
 */
@Mixin(MinecartCommandBlockEditScreen.class)
public abstract class MixinBedrockCommandMinecartScreen {
    @Shadow @Final private MinecartCommandBlock minecart;
    @Unique private boolean viaFabricPlusBedrock$nativeTrackOutputShown;

    @Inject(method = "init", at = @At("HEAD"))
    private void showNativeTrackOutput(final CallbackInfo ci) {
        if (this.viaFabricPlusBedrock$nativeTrackOutputShown || !BedrockInputPermissions.isBedrockConnection()) return;
        this.viaFabricPlusBedrock$nativeTrackOutputShown = true;
        final var connection = ViaFabricPlus.api().userConnection();
        final EntityTracker tracker = connection != null ? connection.get(EntityTracker.class) : null;
        final var entity = tracker != null ? tracker.getEntityByJid(this.minecart.getId()) : null;
        if (entity != null) {
            this.minecart.getCommandBlock().setTrackOutput(CommandMinecartPackets.trackOutput(entity.entityData()));
        }
    }
}

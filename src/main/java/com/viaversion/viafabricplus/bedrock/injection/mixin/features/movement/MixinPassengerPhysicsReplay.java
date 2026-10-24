/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.input.BedrockPhysicalReplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Arrays;
import java.util.Objects;

@Mixin(ClientPacketListener.class)
public abstract class MixinPassengerPhysicsReplay {
    @WrapMethod(method = "handleSetEntityPassengersPacket")
    private void recordPhysicalSeatCommands(final ClientboundSetPassengersPacket packet, final Operation<Void> original) {
        final Minecraft client = Minecraft.getInstance();
        PacketUtils.ensureRunningOnSameThread(packet, (ClientPacketListener) (Object) this, client.packetProcessor());
        if (client.getConnection() != (Object) this) {
            original.call(packet);
            return;
        }
        final var level = client.level;
        final var vehicle = level == null ? null : level.getEntity(packet.getVehicle());
        if (vehicle == null) {
            original.call(packet);
            return;
        }
        final var passengers = Arrays.stream(packet.getPassengers()).mapToObj(level::getEntity).filter(Objects::nonNull).toList();
        BedrockPhysicalReplay.passengers(level, vehicle, passengers, () -> original.call(packet));
    }
}

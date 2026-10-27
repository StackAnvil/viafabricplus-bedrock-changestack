/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.viaversion.viafabricplus.bedrock.input.BedrockPlayerCorrections;
import com.viaversion.viafabricplus.bedrock.input.BedrockPhysicalReplay;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import java.util.Set;

@Mixin(ClientPacketListener.class)
public abstract class MixinPlayerCorrectionPacketListener {
    @Unique private boolean viaFabricPlusBedrock$playerCorrection;
    @Unique private boolean viaFabricPlusBedrock$vehicleCorrection;

    @WrapMethod(method = "handleMovePlayer")
    private void queuePlayerCorrection(final ClientboundPlayerPositionPacket packet, final Operation<Void> original) {
        final Minecraft client = Minecraft.getInstance();
        PacketUtils.ensureRunningOnSameThread(packet, (ClientPacketListener) (Object) this, client.packetProcessor());
        final boolean paired = client.getConnection() == (Object) this && BedrockPlayerCorrections.consumePlayer(packet.id());
        final boolean previous = this.viaFabricPlusBedrock$playerCorrection;
        this.viaFabricPlusBedrock$playerCorrection = paired;
        try {
            original.call(packet);
        } finally {
            this.viaFabricPlusBedrock$playerCorrection = previous;
        }
        if (!paired && client.getConnection() == (Object) this && BedrockInputPermissions.isBedrockConnection()) BedrockPhysicalReplay.teleport(packet.id());
    }

    @WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z"))
    private boolean deferPlayerTransform(final PositionMoveRotation change, final Set<Relative> relatives, final Entity entity,
                                         final boolean teleport, final Operation<Boolean> original) {
        return !this.viaFabricPlusBedrock$playerCorrection && original.call(change, relatives, entity, teleport);
    }

    @WrapMethod(method = "handleMoveVehicle")
    private void queueVehicleCorrection(final ClientboundMoveVehiclePacket packet, final Operation<Void> original) {
        final Minecraft client = Minecraft.getInstance();
        PacketUtils.ensureRunningOnSameThread(packet, (ClientPacketListener) (Object) this, client.packetProcessor());
        final boolean paired = client.getConnection() == (Object) this && BedrockPlayerCorrections.consumeVehicle(packet);
        final boolean previous = this.viaFabricPlusBedrock$vehicleCorrection;
        this.viaFabricPlusBedrock$vehicleCorrection = paired;
        try {
            original.call(packet);
        } finally {
            this.viaFabricPlusBedrock$vehicleCorrection = previous;
        }
        if (!paired && client.getConnection() == (Object) this && BedrockInputPermissions.isBedrockConnection()) BedrockPhysicalReplay.clear();
    }

    @WrapWithCondition(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;absSnapTo(DDDFF)V"))
    private boolean deferVehicleTransform(final Entity actor, final double x, final double y, final double z, final float yaw, final float pitch) {
        return !this.viaFabricPlusBedrock$vehicleCorrection;
    }

    @WrapWithCondition(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/InterpolationHandler;cancel()V"))
    private boolean preserveVehicleInterpolation(final InterpolationHandler interpolation) {
        return !this.viaFabricPlusBedrock$vehicleCorrection;
    }
}

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

/** Gather the controlling passenger's input before the vehicle's movement phase. */
public final class BedrockBoatInput {
    /**
     * Native 1.26.60.5 boats on land follow v' = slip * (slip * v + 0.08) while paddling forward: packed ice (slip 0.98)
     * gave 0.9604 v + 0.0784 and stone (slip 0.6) gave 0.36 v + 0.048 per tick. Java keeps slip * v and adds 0.04, so a
     * ridden Bedrock boat accelerated half as fast and BDS corrected it every six ticks.
     */
    static final float NATIVE_LAND_FORCE = 0.08F;
    /** Native reversing on land: 0.36 v + 0.00576 on stone and 0.9604 v + 0.0095 on packed ice. */
    static final float NATIVE_LAND_REVERSE_FORCE = 0.0096F;
    /** Native turning without forward or reverse input creeps forward by 0.04 * slip squared: 0.36 v + 0.0143 on stone, 0.9604 v + 0.0383 on packed ice. */
    static final float NATIVE_LAND_TURN_FORCE = 0.04F;
    /** Native yaw speed while turning on land: d' = slip * (slip * d +- 1.913) degrees per tick on stone and packed ice. */
    static final float NATIVE_LAND_TURN_RATE = 1.913F;
    /**
     * Above this horizontal speed the native turn acceleration is 0.625 times as large. Packed-ice captures kept 1.876 per
     * tick through 0.0763 block per tick and turned with 1.172 from 0.107 on, including at 1.0.
     */
    static final double NATIVE_FAST_TURN_SPEED = 0.1;
    static final float NATIVE_FAST_TURN_SCALE = 0.625F;

    private BedrockBoatInput() {}

    /** Whether the local player steers this boat on a Bedrock connection. */
    public static boolean nativeLandPhysics(final AbstractBoat boat) {
        final LocalPlayer player = Minecraft.getInstance().player;
        return BedrockInputPermissions.isBedrockConnection() && player != null && boat.getControllingPassenger() == player;
    }

    /** The extra land friction after Java's own, so that the boat keeps slip squared of its speed. */
    public static float landFriction(final float slip) {
        return slip;
    }

    public static float landForwardForce(final float slip) {
        return NATIVE_LAND_FORCE * slip;
    }

    public static float landReverseForce(final float slip) {
        return NATIVE_LAND_REVERSE_FORCE * slip;
    }

    public static float landTurnForce(final float slip) {
        return NATIVE_LAND_TURN_FORCE * slip * slip;
    }

    public static float landTurnRate(final float slip, final double speed) {
        return NATIVE_LAND_TURN_RATE * slip * (speed > NATIVE_FAST_TURN_SPEED ? NATIVE_FAST_TURN_SCALE : 1F);
    }

    public static void beforeTick(final AbstractBoat boat) {
        prepare(boat, Minecraft.getInstance().player, BedrockInputPermissions.isBedrockConnection());
    }

    /**
     * Java boats push every entity within 0.2 blocks of their box on each tick. A native 1.26.60.5 player who leaves a
     * boat stands touching its hull and is not pushed, so the local player keeps its place beside a Bedrock boat. Contact
     * pushes from the player's own collision still apply.
     */
    public static boolean pushes(final Entity entity) {
        return pushes(entity, Minecraft.getInstance().player, BedrockInputPermissions.isBedrockConnection());
    }

    static boolean pushes(final Entity entity, final LocalPlayer player, final boolean bedrock) {
        return !bedrock || player == null || entity != player;
    }

    static boolean prepare(final AbstractBoat boat, final LocalPlayer player, final boolean bedrock) {
        if (!bedrock || player == null || !player.isAlive() || !boat.isAlive()
                || player.level() != boat.level() || player.getVehicle() != boat || player.getRootVehicle() != boat
                || boat.getControllingPassenger() != player || !boat.isLocalInstanceAuthoritative()
                || !PhysicalReplayContext.pollBeforeVehicle(boat, player.input, player.input::tick)) return false;
        final var keys = player.input.keyPresses;
        boat.setInput(keys.left(), keys.right(), keys.forward(), keys.backward());
        return true;
    }
}

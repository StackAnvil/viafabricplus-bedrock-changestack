/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viaversion.api.connection.UserConnection;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.raphimc.viabedrock.protocol.model.Position2f;
import net.raphimc.viabedrock.protocol.model.Position3f;
import net.raphimc.viabedrock.protocol.provider.CameraRotationProvider;

/**
 * Reports the player rotation that the last frame rendered, as the native client sends it for interaction.
 *
 * <p>The native camera blends the rotation sent with the previous tick and the current rotation by the frame's
 * partial tick. After a mouse turn, the next input packet therefore carries a rotation that is only part of the way
 * there. Java's camera shows the new rotation at once, and {@code Entity.turn} moves the previous-tick rotation
 * along with the current one, so the tick rotation is recorded here instead.</p>
 */
public final class BedrockRenderedRotation extends CameraRotationProvider {
    private static LocalPlayer tickPlayer;
    private static float tickPitch;
    private static float tickYaw;
    private static volatile Position2f lastFrame;

    /** Records the rotation that this client tick sends, on the render thread. */
    public static void tick(final Minecraft minecraft) {
        tickPlayer = minecraft.player;
        if (tickPlayer != null) {
            tickPitch = tickPlayer.getXRot();
            tickYaw = tickPlayer.getYRot();
        } else {
            lastFrame = null;
        }
    }

    /** Records the blended rotation for a rendered frame, on the render thread. */
    public static void frame(final float partialTick) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player != tickPlayer) {
            lastFrame = null;
            return;
        }
        lastFrame = new Position2f(
                Mth.lerp(partialTick, tickPitch, player.getXRot()),
                Mth.lerp(partialTick, tickYaw, player.getYRot()));
    }

    @Override
    public Position2f renderedRotation(final UserConnection user, final Position3f rotation) {
        final Position2f frame = lastFrame;
        return frame != null ? frame : super.renderedRotation(user, rotation);
    }
}

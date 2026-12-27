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

package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.MinecraftFixture;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
import com.viaversion.viafabricplus.bedrock.settings.impl.BedrockSettings;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.Connection;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.NativeFishingEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BedrockFishingFeedbackTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void javaBiteAppliesMotionAndShowsBubblesAndWakesWithoutWaitingForPacks() {
        final Minecraft client = mock(Minecraft.class);
        final var level = mock(ClientLevel.class);
        final var listener = mock(ClientPacketListener.class);
        final var connection = mock(Connection.class);
        client.level = level;
        when(client.getConnection()).thenReturn(listener);
        when(listener.getConnection()).thenReturn(connection);
        when(connection.isConnected()).thenReturn(true);
        doAnswer(call -> {
            call.<Runnable>getArgument(0).run();
            return null;
        }).when(client).execute(any(Runnable.class));

        final var hook = mock(FishingHook.class);
        final var uuid = UUID.randomUUID();
        when(hook.getId()).thenReturn(8);
        when(hook.getUUID()).thenReturn(uuid);
        when(level.getEntity(8)).thenReturn(hook);
        when(hook.getX()).thenReturn(1D);
        when(hook.getY()).thenReturn(4.5D);
        when(hook.getZ()).thenReturn(3D);
        when(hook.getBoundingBox()).thenReturn(new AABB(0.875D, 4.5D, 2.875D, 1.125D, 4.75D, 3.125D));
        when(hook.getBbWidth()).thenReturn(0.25F);
        when(level.getBlockState(new BlockPos(1, 4, 3))).thenReturn(Blocks.WATER.defaultBlockState());
        when(hook.getDeltaMovement()).thenReturn(new Vec3(0.125D, 0.25D, -0.5D));

        final var addon = mock(ViaFabricPlusBedrock.class);
        final var settings = mock(BedrockSettings.class);
        when(addon.settings()).thenReturn(settings);
        when(settings.configured(FeelFeature.NATIVE_PARTICLES)).thenReturn(false);
        try (final var minecraft = MinecraftFixture.use(client);
             final var installed = mockStatic(ViaFabricPlusBedrock.class)) {
            installed.when(ViaFabricPlusBedrock::impl).thenReturn(addon);
            BedrockFishingFeedback.accept(connection, new NativeFishingEvent(8, uuid, NativeFishingEvent.Kind.BITE, 0F, 0F, 0F));
        }

        verify(hook).setDeltaMovement(0.125D, -0.25D, -0.5D);
        verify(level).addParticle(ParticleTypes.BUBBLE, 1D, 5D, 3D, 6D, 0D, 0.25D);
        verify(level, times(2)).addParticle(ParticleTypes.FISHING, 1D, 5D, 3D, 6D, 0D, 0.25D);
        verify(client, never()).getResourceManager();
    }
}

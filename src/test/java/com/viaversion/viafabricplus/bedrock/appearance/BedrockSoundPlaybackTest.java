/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.mojang.blaze3d.audio.SoundBuffer;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockChannelAccess;
import net.minecraft.client.sounds.ChannelAccess;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.*;

final class BedrockSoundPlaybackTest {

    @Test
    void stoppedStaticVoicesDeleteTheirBufferOnlyAfterTheSoundThreadReleasesTheSource() {
        final var channels = mock(ChannelAccess.class, withSettings().extraInterfaces(IBedrockChannelAccess.class));
        final var handle = mock(ChannelAccess.ChannelHandle.class);
        final var buffer = mock(SoundBuffer.class);
        BedrockSoundPlayback.discardAfterRelease(channels, handle, buffer);
        verify(buffer, never()).discardAlBuffer();
        final var cleanup = ArgumentCaptor.forClass(Runnable.class);
        verify((IBedrockChannelAccess) channels).viaFabricPlusBedrock$release(eq(handle), cleanup.capture());
        cleanup.getValue().run();
        verify(buffer).discardAlBuffer();
    }

}

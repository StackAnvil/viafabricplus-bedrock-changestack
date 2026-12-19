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

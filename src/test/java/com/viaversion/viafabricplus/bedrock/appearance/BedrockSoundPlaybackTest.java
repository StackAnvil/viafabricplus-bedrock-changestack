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
import com.viaversion.viaversion.api.minecraft.BlockPosition;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.sounds.SoundSource;
import net.raphimc.viabedrock.api.model.SoundPlaybackMessage;
import net.raphimc.viabedrock.protocol.model.PlaySound;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

final class BedrockSoundPlaybackTest {

    @Test
    void musicStopCoversPackMusicBeforeAndAfterDecodeWithoutStoppingEffects() {
        final var state = new BedrockSoundPlayback.State();
        final var decoding = request(state, "pack.loading");
        final var waitingForChannel = request(state, "pack.ready");
        final var effect = request(state, "pack.effect");
        final var music = resolved("music");
        assertTrue(state.resolved(waitingForChannel, music));

        state.stop(new SoundPlaybackMessage.Stop("", false, true));

        assertFalse(state.resolved(decoding, music));
        assertFalse(BedrockSoundPlayback.current(state, 0, 0, waitingForChannel));
        assertTrue(state.resolved(effect, resolved("block")));
        assertTrue(state.resolved(request(state, "pack.next"), music));
    }

    private static BedrockSoundPlayback.ServerRequest request(final BedrockSoundPlayback.State state, final String name) {
        final var sound = new PlaySound(name, new BlockPosition(0, 0, 0), 1, 1, 0, true, null, null, null, null);
        final var request = new BedrockSoundPlayback.ServerRequest(new SoundPlaybackMessage.Play(sound, "", SoundSource.MASTER.ordinal()));
        state.register(request);
        return request;
    }

    private static BedrockBuiltinAssets.Contents.ResolvedSound resolved(final String category) {
        final var event = new BedrockSoundEvent(category, "", 1, 16, false, List.of());
        return new BedrockBuiltinAssets.Contents.ResolvedSound(event, null, null);
    }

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

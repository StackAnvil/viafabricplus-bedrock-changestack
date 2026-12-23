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

import net.minecraft.client.sounds.JOrbisAudioStream;
import net.pistonmaster.cubeconverter.resource.WaveSound;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/** Decodes Bedrock samples without an audio device or an external converter. */
final class BedrockSoundFile {
    private BedrockSoundFile() {}

    static BedrockSoundBank.Audio read(final byte[] bytes) throws IOException {
        if (bytes == null || bytes.length < 4 || bytes.length > BedrockBuiltinAssets.MAX_FILE_BYTES)
            throw new IOException("Missing or oversized Bedrock sound file");
        final ByteBuffer data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        return switch (data.getInt(0)) {
            // Server and resource packs can still ship native FSB5 banks.
            case 0x35425346 -> BedrockSoundBank.read(bytes);
            // The bundled library stores its banks as Opus under the original .fsb paths.
            case BedrockOpusSound.MAGIC -> BedrockOpusSound.read(bytes);
            case 0x5367674F -> vorbis(bytes, data);
            case 0x46464952 -> {
                final var wave = WaveSound.read(bytes);
                yield new BedrockSoundBank.Audio(wave.pcm(), wave.sampleRate(), wave.channels(), wave.frames(), 0, 0);
            }
            default -> throw new IOException("Unsupported Bedrock sound file format");
        };
    }

    private static BedrockSoundBank.Audio vorbis(final byte[] bytes, final ByteBuffer data)
            throws IOException {
        // Check dimensions before JOrbis allocates its channel buffers. Check every page
        // and the final granule before allocating PCM. The final granule bounds the output:
        // JOrbisAudioStream trims longer decodes to it, and a stream that starts after
        // granule zero decodes fewer frames. Keep the decoded frames without padding.
        final int first = pageEnd(data, 0);
        final int header = 27 + Byte.toUnsignedInt(data.get(26));
        if (data.get(5) != 2 || first - header < 30 || data.get(header) != 1
                || data.getInt(header + 1) != 0x62726F76 || data.getShort(header + 5) != 0x7369
                || data.getInt(header + 7) != 0 || (data.get(header + 29) & 1) == 0)
            throw new IOException("Invalid Bedrock Vorbis identification header");
        final int channels = Byte.toUnsignedInt(data.get(header + 11));
        final int rate = data.getInt(header + 12);
        final int blocks = Byte.toUnsignedInt(data.get(header + 28));
        if (channels < 1 || channels > 2 || rate < 1000 || rate > 192000
                || (blocks & 15) < 6 || (blocks >>> 4) > 13 || (blocks & 15) > (blocks >>> 4))
            throw new IOException("Unsupported Bedrock Vorbis dimensions");
        final int serial = data.getInt(14);
        long samples = -1;
        int sequence = data.getInt(18);
        for (int cursor = 0; cursor < bytes.length; sequence++) {
            final int end = pageEnd(data, cursor);
            final int flags = Byte.toUnsignedInt(data.get(cursor + 5));
            if (data.getInt(cursor + 14) != serial || data.getInt(cursor + 18) != sequence
                    || (flags & ~7) != 0 || cursor != 0 && (flags & 2) != 0
                    || (flags & 4) != 0 && end != bytes.length)
                throw new IOException("Invalid Bedrock Vorbis page sequence");
            if (end == bytes.length) {
                if ((flags & 4) == 0)
                    throw new IOException("Truncated Bedrock Vorbis stream");
                samples = data.getLong(cursor + 6);
            }
            cursor = end;
        }
        final long size = samples * channels * 2;
        if (samples <= 0 || samples > BedrockSoundBank.MAX_PCM_BYTES / (channels * 2)
                || size > BedrockSoundBank.MAX_PCM_BYTES)
            throw new IOException("Invalid Bedrock Vorbis sample count");
        final ByteBuffer pcm = ByteBuffer.allocate((int) size).order(ByteOrder.LITTLE_ENDIAN);
        try (final var stream = new JOrbisAudioStream(new ByteArrayInputStream(bytes))) {
            if (stream.getFormat().getChannels() != channels || stream.getFormat().getSampleRate() != rate)
                throw new IOException("Inconsistent Bedrock Vorbis format");
            while (stream.readChunk(sample -> {
                if (!Float.isFinite(sample)) throw new IllegalArgumentException("Non-finite Vorbis sample");
                pcm.putShort((short) Math.clamp(Math.round(sample * 32768F), Short.MIN_VALUE, Short.MAX_VALUE));
            })) { /* JOrbis advances through the bounded input one packet at a time. */ }
            if (pcm.position() == 0) throw new IOException("Empty Bedrock Vorbis stream");
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid Bedrock Vorbis stream", invalid);
        }
        final int frames = pcm.position() / (channels * 2);
        return new BedrockSoundBank.Audio(pcm.position() == pcm.capacity() ? pcm.array() : Arrays.copyOf(pcm.array(), pcm.position()),
                rate, channels, frames, 0, 0);
    }

    private static int pageEnd(final ByteBuffer data, final int cursor) throws IOException {
        if ((long) cursor + 27 > data.limit() || data.getInt(cursor) != 0x5367674F
                || data.get(cursor + 4) != 0)
            throw new IOException("Invalid Bedrock Ogg page header");
        final int segments = Byte.toUnsignedInt(data.get(cursor + 26));
        int end = cursor + 27 + segments;
        if (end > data.limit()) throw new IOException("Truncated Bedrock Ogg segment table");
        for (int index = 0; index < segments; index++)
            end += Byte.toUnsignedInt(data.get(cursor + 27 + index));
        if (end > data.limit()) throw new IOException("Truncated Bedrock Ogg page");
        return end;
    }
}

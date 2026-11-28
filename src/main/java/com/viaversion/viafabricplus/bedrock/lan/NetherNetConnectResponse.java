/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * Copyright (C) 2026 Peaks2000 - https://github.com/Peaks2000
 *
 * Adapted from NetherNetDiscoveryPacketFixer in ViaFabricPlusPeaks by Peaks2000:
 * https://github.com/Peaks2000/ViaFabricPlusPeaks/commit/b3d907a487495994250083f4e7fabfca8e995f25
 * Modified by StackAnvil in 2026: renamed and moved into the Bedrock add-on.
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

package com.viaversion.viafabricplus.bedrock.lan;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;

/** Repairs the length field on client-hosted LAN answers that omit trailing SDP attributes. */
public final class NetherNetConnectResponse {

    private static final int HEADER_LENGTH = Long.BYTES + Integer.BYTES;

    private NetherNetConnectResponse() {
    }

    public static int repairLength(final ByteBuf packet) {
        final int start = packet.readerIndex();
        if (packet.readableBytes() < HEADER_LENGTH) {
            return 0;
        }

        final int declaredLength = packet.getIntLE(start + Long.BYTES);
        final int availableLength = packet.readableBytes() - HEADER_LENGTH;
        if (declaredLength < 0 || declaredLength >= availableLength) {
            return 0;
        }

        final int bodyStart = start + HEADER_LENGTH;
        final String declared = packet.toString(bodyStart, declaredLength, StandardCharsets.UTF_8);
        if (!declared.startsWith("CONNECTRESPONSE ")) {
            return 0;
        }

        final String omitted = packet.toString(bodyStart + declaredLength,
            availableLength - declaredLength, StandardCharsets.UTF_8);
        if (!omitted.contains("a=ice-ufrag:") || !omitted.contains("a=ice-pwd:")
            || !omitted.contains("a=fingerprint:") || !omitted.contains("a=setup:")) {
            return 0;
        }

        packet.setIntLE(start + Long.BYTES, availableLength);
        return availableLength - declaredLength;
    }

}

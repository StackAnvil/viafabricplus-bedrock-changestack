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

package com.viaversion.viafabricplus.bedrock.party;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import com.viaversion.viaversion.api.protocol.packet.ServerboundPacketType;
import com.viaversion.viaversion.api.protocol.packet.State;
import com.viaversion.viaversion.api.type.Types;

import net.minecraft.client.Minecraft;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.types.BedrockTypes;

/** The protocol 2193 destination-cookie handshake is handled locally, without a Java packet. */
public final class BedrockPartyPackets {
    private static final int SEND_DESTINATION_COOKIE = 349;

    private enum ResponsePacket implements ServerboundPacketType {
        DESTINATION_COOKIE_RESPONSE;

        @Override
        public int getId() {
            return 350;
        }

        @Override
        public String getName() {
            return this.name();
        }
    }

    private BedrockPartyPackets() {}

    public static boolean handle(final PacketWrapper wrapper) {
        if (wrapper.getId() != SEND_DESTINATION_COOKIE) return false;
        if (wrapper.user().getProtocolInfo().getServerState() != State.PLAY) {
            wrapper.cancel();
            return true;
        }
        final String cookie = wrapper.read(BedrockTypes.STRING);
        final String intent = wrapper.read(BedrockTypes.STRING);
        final String name = wrapper.read(BedrockTypes.STRING);
        final var connection = wrapper.user();
        wrapper.cancel();
        Minecraft.getInstance()
                .execute(
                        () -> {
                            if (ViaFabricPlus.api().userConnection() != connection
                                    || !connection.getChannel().isActive()) return;
                            final boolean accepted =
                                    BedrockPartyTravel.receiveCookie(cookie, intent, name);
                            final PacketWrapper response =
                                    PacketWrapper.create(
                                            ResponsePacket.DESTINATION_COOKIE_RESPONSE, connection);
                            response.write(BedrockTypes.STRING, cookie);
                            response.write(Types.BOOLEAN, accepted);
                            response.sendToServer(BedrockProtocol.class);
                        });
        return true;
    }
}

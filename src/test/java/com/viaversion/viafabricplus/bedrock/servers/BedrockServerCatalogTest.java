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

package com.viaversion.viafabricplus.bedrock.servers;

import com.google.gson.JsonParser;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BedrockServerCatalogTest {

    @Test
    void keepsHostedAndDirectExperiencesTogetherInCatalogOrderRegardlessOfLegacyRank() throws Exception {
        final var response = JsonParser.parseString("""
            {"data":{"Items":[
              {"Id":"hosted","Title":{"NEUTRAL":"Hosted"},"DisplayProperties":{"url":"","experienceId":"world"}},
              {"Id":"direct","Title":{"NEUTRAL":"Direct"},"DisplayProperties":{"url":"example.test","port":19132}},
              {"Id":"legacy","Title":{"NEUTRAL":"Legacy"},"DisplayProperties":{"rank":3}}
            ]}}
            """).getAsJsonObject();

        final var servers = BedrockServerCatalog.parse(response);
        assertEquals(3, servers.size());
        assertEquals("world", servers.getFirst().experienceId());
        assertFalse(servers.getFirst().hasAddress());
        assertEquals("example.test:19132", servers.get(1).address());
        assertEquals("legacy", servers.getLast().experienceId());
    }

    @Test
    void creatorNetherNetJoinsKeepTheNetworkIdWithoutAnIpAddressOrPort() throws Exception {
        final var response = JsonParser.parseString("""
            {"result":{"networkProtocol":"NetherNet_JsonRpc","netherNetId":"12345678-1234-1234-1234-123456789abc",
              "destinationInfo":{"experienceName":"Example"}}}
            """).getAsJsonObject();
        final var join = BedrockServerCatalog.parseJoin(response);
        assertEquals("12345678-1234-1234-1234-123456789abc", join.address());
        assertEquals("NetherNet_JsonRpc", join.networkProtocol());
    }

    @Test
    void httpNetherNetJoinsUseTheSignalingHostAndPort() throws Exception {
        final var response = JsonParser.parseString("""
            {"result":{"networkProtocol":"NetherNet","ipV4Address":"example.test","port":19132}}
            """).getAsJsonObject();
        final var join = BedrockServerCatalog.parseJoin(response);
        assertEquals("nethernet://example.test:19132", join.address());
        assertEquals("NetherNet", join.networkProtocol());
    }

    @Test
    void socketJoinsRetainTheirAdvertisedPort() throws Exception {
        final var response = JsonParser.parseString("""
            {"result":{"ipV4Address":"127.0.0.1","port":19132}}
            """).getAsJsonObject();
        assertEquals("127.0.0.1:19132", BedrockServerCatalog.parseJoin(response).address());
    }

    @Test
    void aNetherNetJoinCannotUseAnIpFallbackWhenTheNetworkIdIsMissing() {
        final var response = JsonParser.parseString("""
            {"result":{"networkProtocol":"NetherNet_JsonRpc","ipV4Address":"127.0.0.1","port":19132}}
            """).getAsJsonObject();
        assertThrows(IOException.class, () -> BedrockServerCatalog.parseJoin(response));
    }

}

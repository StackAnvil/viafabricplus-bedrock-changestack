/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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

/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.lan;

import java.net.InetSocketAddress;
import org.jetbrains.annotations.Nullable;

/** A verified LAN reply and the connection details supplied by that reply. */
public record BedrockLanWorld(Transport transport, InetSocketAddress responder, long networkId,
                              String name, String version, int protocol, int players, int maxPlayers,
                              boolean acceptsOnlineAuth, boolean acceptsSelfSignedAuth, @Nullable String nonce) {

    public enum Transport {
        NETHERNET, RAKNET
    }

    public enum AuthMode {
        ONLINE, SELF_SIGNED
    }

    public boolean compatible(final int supportedProtocol) {
        return this.protocol == supportedProtocol;
    }

    public boolean full() {
        return this.maxPlayers > 0 && this.players >= this.maxPlayers;
    }

}

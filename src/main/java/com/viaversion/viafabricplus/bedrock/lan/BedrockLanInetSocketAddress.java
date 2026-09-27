/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.lan;

import java.net.InetSocketAddress;

/** Carries a RakNet LAN selection through vanilla's address resolver. */
public final class BedrockLanInetSocketAddress extends InetSocketAddress {

    private final BedrockLanAddress lanAddress;

    public BedrockLanInetSocketAddress(final BedrockLanAddress lanAddress) {
        super(lanAddress.world().responder().getAddress(), lanAddress.world().responder().getPort());
        this.lanAddress = lanAddress;
    }

    public BedrockLanAddress lanAddress() {
        return this.lanAddress;
    }

}

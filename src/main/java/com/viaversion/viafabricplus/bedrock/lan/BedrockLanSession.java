/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.lan;

import com.viaversion.viaversion.api.connection.StorableObject;
import org.jetbrains.annotations.Nullable;

/** Per-connection metadata used by signaling, login, and client data. */
public record BedrockLanSession(BedrockLanAddress address) implements StorableObject {

    public @Nullable String nonce() {
        return this.address.world().nonce();
    }

}

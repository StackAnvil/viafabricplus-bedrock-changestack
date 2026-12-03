/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import net.raphimc.viabedrock.api.model.NativeHudInputs;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeHudPayloadTest {

    @Test
    void everyCoreHudKindHasAnOverlay() {
        for (final NativeHudInputs.Kind kind : NativeHudInputs.Kind.values()) {
            final var payload = new NativeHudPayload(NativeHudInputs.clear(1, kind));
            assertEquals(kind.name(), payload.kind().name());
        }
    }

}
